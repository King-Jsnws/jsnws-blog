package com.vates.server.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.vates.server.common.ApiException;
import com.vates.server.common.Result;
import com.vates.server.entity.ResourceInfo;
import com.vates.server.entity.SysConfig;
import com.vates.server.entity.WebInfo;
import com.vates.server.mapper.ResourceMapper;
import com.vates.server.mapper.SysConfigMapper;
import com.vates.server.mapper.WebInfoMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 资源模块：本地上传、资源记录管理、七牛 token
 */
@RestController
public class ResourceController extends BaseController {

    private static final Logger log = LoggerFactory.getLogger(ResourceController.class);

    /** 上传目录对账/去重串行化，避免并发请求重复插入资源记录或重复落盘同一张图片 */
    private static final Object SYNC_LOCK = new Object();

    /** 图片内容摘要缓存：绝对路径 -> 修改时间/大小/摘要，文件未变化时无需重复读取 */
    private static final Map<String, DigestEntry> DIGEST_CACHE = new ConcurrentHashMap<>();

    private final ResourceMapper resourceMapper;
    private final SysConfigMapper sysConfigMapper;
    private final WebInfoMapper webInfoMapper;

    @Value("${vates.upload-base-dir}")
    private String uploadBaseDir;

    @Value("${vates.upload-url-prefix}")
    private String uploadUrlPrefix;

    /** 音乐文件存放目录（与 nginx 的 /media/music/ alias 对应） */
    @Value("${vates.media-music-dir:./media/music}")
    private String mediaMusicDir;

    /** 音乐文件对外访问地址前缀（nginx 映射 /media/music/，后端也做同路径映射便于本地访问） */
    @Value("${vates.media-music-url-prefix:http://localhost:8081/media/music}")
    private String mediaMusicUrlPrefix;

    public ResourceController(ResourceMapper resourceMapper, SysConfigMapper sysConfigMapper,
                              WebInfoMapper webInfoMapper) {
        this.resourceMapper = resourceMapper;
        this.sysConfigMapper = sysConfigMapper;
        this.webInfoMapper = webInfoMapper;
    }

    /** 允许上传的扩展名（按类型归类，统一小写） */
    private static final java.util.Set<String> IMAGE_EXT = new java.util.HashSet<>(java.util.Arrays.asList(
            "jpg", "jpeg", "png", "gif", "webp", "bmp", "ico"));
    private static final java.util.Set<String> AUDIO_EXT = new java.util.HashSet<>(java.util.Arrays.asList(
            "mp3", "m4a", "wav", "ogg", "flac", "aac"));
    private static final java.util.Set<String> VIDEO_EXT = new java.util.HashSet<>(java.util.Arrays.asList(
            "mp4", "webm", "mov", "m4v"));

    /** 音乐管理专用上传类型与限制 */
    private static final String TYPE_MUSIC_URL = "musicUrl";
    private static final String TYPE_MUSIC_COVER = "musicCover";
    private static final java.util.Set<String> MUSIC_URL_EXT = new java.util.HashSet<>(java.util.Arrays.asList(
            "mp3", "flac", "wav", "m4a", "aac", "ogg"));
    private static final java.util.Set<String> MUSIC_COVER_EXT = new java.util.HashSet<>(java.util.Arrays.asList(
            "jpg", "jpeg", "png", "webp"));
    private static final long MUSIC_URL_MAX_BYTES = 200L * 1024 * 1024;
    private static final long MUSIC_COVER_MAX_BYTES = 10L * 1024 * 1024;

    /**
     * 本地上传（multipart：file, type, originalName）
     * 返回可直接访问的 URL 字符串。key 一律由服务端生成，忽略客户端传入值。
     */
    @PostMapping("/resource/upload")
    public Result<String> upload(@RequestParam("file") MultipartFile file,
                                 @RequestParam(value = "type", required = false) String type,
                                 @RequestParam(value = "storeType", required = false, defaultValue = "local") String storeType,
                                 @RequestParam(value = "register", required = false, defaultValue = "false") boolean register) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new ApiException("文件不能为空！");
        }
        String original = file.getOriginalFilename();
        String ext = "";
        if (original != null && original.contains(".")) {
            ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase();
        }
        String mime = file.getContentType() == null ? "" : file.getContentType().toLowerCase();

        // 音乐管理专用上传：音频落 media/music；封面走 musicCover 目录，沿用本地上传目录与资源登记逻辑
        if (TYPE_MUSIC_URL.equals(type)) {
            return Result.ok(saveMusicFile(file, ext, mime, original, register, storeType));
        }
        if (TYPE_MUSIC_COVER.equals(type)) {
            if (!MUSIC_COVER_EXT.contains(ext)) {
                throw new ApiException("音乐封面仅支持 jpg、jpeg、png、webp 格式！");
            }
            if (file.getSize() > MUSIC_COVER_MAX_BYTES) {
                throw new ApiException("音乐封面不能超过 10MB！");
            }
        }

        boolean allowed;
        if (IMAGE_EXT.contains(ext)) {
            allowed = mime.startsWith("image/") && !mime.contains("svg");
        } else if (AUDIO_EXT.contains(ext)) {
            allowed = mime.startsWith("audio/");
        } else if (VIDEO_EXT.contains(ext)) {
            allowed = mime.startsWith("video/");
        } else {
            allowed = false;
        }
        if (!allowed) {
            throw new ApiException("不支持的文件类型，仅允许常见图片、音频、视频！");
        }

        String folder = (type == null || type.isEmpty() ? "resource" : type).replaceAll("[^a-zA-Z0-9_-]", "");
        if (folder.isEmpty()) {
            folder = "resource";
        }
        String safeKey = folder + "/" + UUID.randomUUID().toString().replace("-", "") + "." + ext;

        File base = new File(uploadBaseDir).getAbsoluteFile();
        File target = new File(base, safeKey);

        // 图片按内容摘要去重：系统里已有内容完全相同的图片时，直接复用已有文件与访问地址，
        // 不重复落盘、不重复登记资源记录。其它类型文件仍按原逻辑直接落盘。
        if (IMAGE_EXT.contains(ext)) {
            synchronized (SYNC_LOCK) {
                Path temp = Files.createTempFile("vates-upload-", ".part");
                String digest;
                try {
                    digest = copyAndDigest(file.getInputStream(), temp);
                    File existing = findSameContentImage(base, digest);
                    if (existing != null) {
                        String existingKey = base.toPath().relativize(existing.toPath()).toString().replace("\\", "/");
                        String existingUrl = uploadUrlPrefix + "/" + existingKey;
                        log.info("图片内容重复，复用已有文件：{} <- {}", existingKey, original);
                        if (register) {
                            registerExistingFile(existing, existingKey, existingUrl, original, storeType);
                        }
                        return Result.ok(existingUrl);
                    }
                    if (!target.getParentFile().exists()) {
                        target.getParentFile().mkdirs();
                    }
                    Files.move(temp, target.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    DIGEST_CACHE.put(target.getAbsolutePath(),
                            new DigestEntry(target.lastModified(), target.length(), digest));
                } finally {
                    Files.deleteIfExists(temp);
                }
            }
        } else {
            if (!target.getParentFile().exists()) {
                target.getParentFile().mkdirs();
            }
            file.transferTo(target);
        }

        String url = uploadUrlPrefix + "/" + safeKey.replace("\\", "/");

        // 仅「资源管理」页上传时登记资源记录，避免影响其他页面（如网站设置）的本地图片上传。
        // 七牛上传仍由前端上传成功后调用 /resource/saveResource 登记。
        if (register) {
            ResourceInfo resource = new ResourceInfo();
            resource.setPath(url);
            resource.setName(safeKey);
            resource.setOriginalName(original);
            resource.setSize(file.getSize());
            resource.setMimeType(mime);
            resource.setType(folder);
            resource.setStoreType(storeType);
            resource.setStatus(true);
            resource.setCreateTime(new Date());
            resourceMapper.insert(resource);
        }

        return Result.ok(url);
    }

    /** 保存资源记录（上传成功后由前端调用登记） */
    @PostMapping("/resource/saveResource")
    public Result<Void> saveResource(@RequestBody Map<String, Object> body) {
        ResourceInfo resource = new ResourceInfo();
        resource.setPath(strVal(body.get("path")));
        resource.setName(strVal(body.get("name")));
        resource.setOriginalName(strVal(body.get("originalName")));
        Object size = body.get("size");
        if (size instanceof Number) {
            resource.setSize(((Number) size).longValue());
        }
        resource.setMimeType(strVal(body.get("mimeType")));
        resource.setType(strVal(body.get("type")));
        resource.setStoreType(strVal(body.get("storeType")) == null ? "local" : strVal(body.get("storeType")));
        resource.setStatus(true);
        resource.setCreateTime(new Date());
        resourceMapper.insert(resource);
        return Result.ok();
    }

    /** 资源记录分页（管理员） */
    @PostMapping("/resource/listResource")
    public Result<Page<ResourceInfo>> listResource(@RequestBody Map<String, Object> params) {
        syncUploadedFiles();
        syncReferencedBackground();
        Page<ResourceInfo> page = new Page<>(longVal(params.get("current"), 1), longVal(params.get("size"), 10));
        QueryWrapper<ResourceInfo> wrapper = new QueryWrapper<>();
        String resourceType = strVal(params.get("resourceType"));
        if (resourceType != null && !resourceType.isEmpty()) {
            wrapper.eq("type", resourceType);
        }
        wrapper.orderByDesc("create_time");
        return Result.ok(resourceMapper.selectPage(page, wrapper));
    }

    /** 删除资源记录并清理本地文件（管理员） */
    @PostMapping("/resource/deleteResource")
    public Result<Void> deleteResource(@RequestParam("path") String path) {
        // 同一文件可能对应多条资源记录（内容去重复用），按路径取最新一条删除，
        // 不能假设只有一条，否则重复记录时删除接口会直接报错
        List<ResourceInfo> matches = resourceMapper.selectList(new QueryWrapper<ResourceInfo>()
                .eq("path", path).orderByDesc("id"));
        ResourceInfo resource = matches.isEmpty() ? null : matches.get(0);
        if (resource != null) {
            if ("local".equals(resource.getStoreType())) {
                // 同一文件可能被多条记录引用（内容去重复用），仍有引用时只删记录，不删文件
                boolean referenced = resource.getName() != null
                        && resourceMapper.selectCount(new QueryWrapper<ResourceInfo>()
                        .eq("name", resource.getName()).ne("id", resource.getId())) > 0;
                if (referenced) {
                    log.info("文件仍被其它资源记录引用，仅删除记录：{}", resource.getName());
                } else if ("musicUrl".equals(resource.getType())) {
                    deleteMusicFile(resource.getName());
                } else {
                    deleteLocalFile(resource.getName());
                }
            }
            resourceMapper.deleteById(resource.getId());
        }
        return Result.ok();
    }

    /** 启用/禁用资源记录（管理员） */
    @GetMapping("/resource/changeResourceStatus")
    public Result<Void> changeResourceStatus(@RequestParam("id") Long id,
                                             @RequestParam("flag") Boolean flag) {
        ResourceInfo resource = resourceMapper.selectById(id);
        if (resource == null) {
            throw new ApiException("资源不存在！");
        }
        resource.setStatus(flag);
        resourceMapper.updateById(resource);
        return Result.ok();
    }

    /** 七牛云上传 token（未配置时如实报错，不返回假数据） */
    @GetMapping("/qiniu/getUpToken")
    public Result<String> getUpToken(@RequestParam(value = "key", required = false) String key) {
        SysConfig config = sysConfigMapper.selectOne(new QueryWrapper<SysConfig>()
                .eq("config_key", "qiniuUrl").last("LIMIT 1"));
        if (config == null || config.getConfigValue() == null || config.getConfigValue().isEmpty()) {
            throw new ApiException("七牛云未配置，请在后台系统管理-系统配置中设置七牛云参数，或使用本地上传");
        }
        throw new ApiException("七牛云上传未接入，请使用本地上传（storeType=local）");
    }

    /**
     * 把上传目录里已经存在、但 resource 表还没有登记的文件补登记为资源记录。
     * 文章封面、文章图片、随机封面、评论图片等页面上传时不会写 resource 表，
     * 若只看表，资源管理就会看不到这些文件（按类型筛选还会是空列表）。
     * 这里在查询前做一次对账，保证资源管理能列出并能管理全部已上传文件。
     */
    private void syncUploadedFiles() {
        File base = new File(uploadBaseDir).getAbsoluteFile();
        if (!base.isDirectory()) {
            return;
        }
        synchronized (SYNC_LOCK) {
            Set<String> known = new HashSet<>();
            for (Object name : resourceMapper.selectObjs(new QueryWrapper<ResourceInfo>().select("name"))) {
                if (name != null) {
                    known.add(String.valueOf(name));
                }
            }
            File[] folders = base.listFiles(File::isDirectory);
            if (folders == null) {
                return;
            }
            for (File folder : folders) {
                String type = folder.getName();
                File[] files = folder.listFiles(File::isFile);
                if (files == null) {
                    continue;
                }
                for (File file : files) {
                    String key = type + "/" + file.getName();
                    if (known.contains(key)) {
                        continue;
                    }
                    ResourceInfo resource = new ResourceInfo();
                    resource.setPath(uploadUrlPrefix + "/" + key);
                    resource.setName(key);
                    resource.setOriginalName(file.getName());
                    resource.setSize(file.length());
                    resource.setMimeType(guessMimeType(file.getName()));
                    resource.setType(type);
                    resource.setStoreType("local");
                    resource.setStatus(true);
                    resource.setCreateTime(new Date(file.lastModified()));
                    resourceMapper.insert(resource);
                    known.add(key);
                }
            }
            syncMusicFiles(known);
        }
    }

    /**
     * 音乐文件不在 resource 目录，而是存放在 media/music（nginx 以 /media/music/ 暴露），
     * 音乐管理里也不会写 resource 表，所以单独对账一次，统一登记为 musicUrl 类型。
     */
    private void syncMusicFiles(Set<String> known) {
        File musicDir = new File(mediaMusicDir).getAbsoluteFile();
        if (!musicDir.isDirectory()) {
            return;
        }
        File[] files = musicDir.listFiles(File::isFile);
        if (files == null) {
            return;
        }
        for (File file : files) {
            String key = "musicUrl/" + file.getName();
            if (known.contains(key)) {
                continue;
            }
            ResourceInfo resource = new ResourceInfo();
            resource.setPath(mediaMusicUrlBase() + "/" + file.getName());
            resource.setName(key);
            resource.setOriginalName(file.getName());
            resource.setSize(file.length());
            resource.setMimeType(guessMimeType(file.getName()));
            resource.setType("musicUrl");
            resource.setStoreType("local");
            resource.setStatus(true);
            resource.setCreateTime(new Date(file.lastModified()));
            resourceMapper.insert(resource);
            known.add(key);
        }
    }

    /**
     * 在上传目录里查找内容摘要相同的图片文件。
     * 只比对图片扩展名，摘要按「路径 + 修改时间 + 大小」缓存，目录里文件没变时不会重复读取内容。
     */
    private File findSameContentImage(File base, String digest) {
        File[] folders = base.listFiles(File::isDirectory);
        if (folders == null) {
            return null;
        }
        Map<String, DigestEntry> snapshot = new HashMap<>();
        File matched = null;
        for (File folder : folders) {
            File[] files = folder.listFiles(File::isFile);
            if (files == null) {
                continue;
            }
            for (File file : files) {
                if (!IMAGE_EXT.contains(extensionOf(file.getName()))) {
                    continue;
                }
                String path = file.getAbsolutePath();
                long lastModified = file.lastModified();
                long size = file.length();
                DigestEntry cached = DIGEST_CACHE.get(path);
                String fileDigest;
                if (cached != null && cached.lastModified == lastModified && cached.size == size) {
                    fileDigest = cached.digest;
                } else {
                    try {
                        fileDigest = sha256(file);
                    } catch (IOException e) {
                        log.warn("读取图片摘要失败，跳过去重比对：{}", path, e);
                        continue;
                    }
                }
                snapshot.put(path, new DigestEntry(lastModified, size, fileDigest));
                if (matched == null && fileDigest.equals(digest)) {
                    matched = file;
                }
            }
        }
        DIGEST_CACHE.clear();
        DIGEST_CACHE.putAll(snapshot);
        return matched;
    }

    /** 复用已有文件时补登记资源记录；该文件已登记过则不再新增 */
    private void registerExistingFile(File existing, String key, String url, String original, String storeType) {
        Long referenced = resourceMapper.selectCount(new QueryWrapper<ResourceInfo>().eq("name", key));
        if (referenced != null && referenced > 0) {
            return;
        }
        ResourceInfo resource = new ResourceInfo();
        resource.setPath(url);
        resource.setName(key);
        resource.setOriginalName(original);
        resource.setSize(existing.length());
        resource.setMimeType(guessMimeType(existing.getName()));
        int slash = key.indexOf('/');
        resource.setType(slash > 0 ? key.substring(0, slash) : key);
        resource.setStoreType(storeType);
        resource.setStatus(true);
        resource.setCreateTime(new Date());
        resourceMapper.insert(resource);
    }

    /** 把上传流写入临时文件并返回其 SHA-256 摘要 */
    private String copyAndDigest(InputStream in, Path target) throws IOException {
        MessageDigest md = newSha256();
        try (InputStream input = in; OutputStream out = Files.newOutputStream(target)) {
            byte[] buf = new byte[8192];
            int len;
            while ((len = input.read(buf)) != -1) {
                md.update(buf, 0, len);
                out.write(buf, 0, len);
            }
        }
        return toHex(md.digest());
    }

    /** 计算文件内容的 SHA-256 摘要 */
    private String sha256(File file) throws IOException {
        MessageDigest md = newSha256();
        try (InputStream in = Files.newInputStream(file.toPath())) {
            byte[] buf = new byte[8192];
            int len;
            while ((len = in.read(buf)) != -1) {
                md.update(buf, 0, len);
            }
        }
        return toHex(md.digest());
    }

    private MessageDigest newSha256() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 不可用", e);
        }
    }

    private String toHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            sb.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
        }
        return sb.toString();
    }

    private String extensionOf(String filename) {
        int dot = filename.lastIndexOf('.');
        return dot < 0 ? "" : filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    /**
     * 站点设置里引用的背景图可能来自站内内置资源（如 /images/home-default-bg.jpg），
     * 这类文件不在上传目录里，按目录对账不会登记。这里把被引用的站内背景图补登记为
     * 「背景图片」，保证资源管理按该类型筛选时能看到并管理。
     * storeType 记为 builtin：删除资源时只删记录，不删除内置文件。
     */
    private void syncReferencedBackground() {
        WebInfo webInfo = webInfoMapper.selectById(1L);
        if (webInfo == null) {
            return;
        }
        String path = webInfo.getBackgroundImage();
        if (path == null || path.trim().isEmpty()) {
            return;
        }
        path = path.trim();
        // 只登记站内绝对路径；外链和上传目录中的文件分别跳过（后者已由目录对账登记）
        if (!path.startsWith("/") || path.startsWith("//") || path.startsWith(uploadUrlPrefix + "/")) {
            return;
        }
        String name = "builtin" + path;
        synchronized (SYNC_LOCK) {
            Long count = resourceMapper.selectCount(new QueryWrapper<ResourceInfo>().eq("name", name));
            if (count != null && count > 0) {
                return;
            }
            String fileName = path.substring(path.lastIndexOf('/') + 1);
            ResourceInfo resource = new ResourceInfo();
            resource.setPath(path);
            resource.setName(name);
            resource.setOriginalName(fileName);
            resource.setSize(0L);
            resource.setMimeType(guessMimeType(fileName));
            resource.setType("webBackgroundImage");
            resource.setStoreType("builtin");
            resource.setStatus(true);
            resource.setCreateTime(new Date());
            resourceMapper.insert(resource);
        }
    }

    /** 按扩展名推断 MIME，供补登记的文件在列表里正确显示为图片/音频/视频 */
    private String guessMimeType(String filename) {
        int dot = filename.lastIndexOf('.');
        String ext = dot < 0 ? "" : filename.substring(dot + 1).toLowerCase();
        if (IMAGE_EXT.contains(ext)) {
            if ("png".equals(ext)) return "image/png";
            if ("gif".equals(ext)) return "image/gif";
            if ("webp".equals(ext)) return "image/webp";
            if ("bmp".equals(ext)) return "image/bmp";
            if ("ico".equals(ext)) return "image/x-icon";
            return "image/jpeg";
        }
        if (AUDIO_EXT.contains(ext)) {
            if ("mp3".equals(ext)) return "audio/mpeg";
            if ("wav".equals(ext)) return "audio/wav";
            if ("ogg".equals(ext)) return "audio/ogg";
            if ("flac".equals(ext)) return "audio/flac";
            return "audio/mp4";
        }
        if (VIDEO_EXT.contains(ext)) {
            if ("webm".equals(ext)) return "video/webm";
            if ("mov".equals(ext)) return "video/quicktime";
            return "video/mp4";
        }
        return "application/octet-stream";
    }

    /**
     * 删除上传目录内的本地文件。
     * name 来自资源记录（客户端可写），规范化后必须仍位于 uploadBaseDir 之内，
     * 否则跳过删除并记日志，避免通过 ../ 删掉上传目录之外的文件。
     */
    private void deleteLocalFile(String name) {
        if (name == null || name.isEmpty()) {
            return;
        }
        try {
            File base = new File(uploadBaseDir).getCanonicalFile();
            File file = new File(base, name).getCanonicalFile();
            if (!file.getPath().startsWith(base.getPath() + File.separator)) {
                log.warn("拒绝删除上传目录之外的文件：{}", name);
                return;
            }
            if (file.isFile() && file.exists() && !file.delete()) {
                log.warn("删除本地文件失败：{}", file.getPath());
            }
        } catch (IOException e) {
            log.warn("删除本地文件失败：{}", name, e);
        }
    }

    /**
     * 删除 media/music 下的音乐文件。
     * name 形如 musicUrl/xxx.flac，只取文件名，禁止带路径分隔符，避免越出音乐目录。
     */
    private void deleteMusicFile(String name) {
        if (name == null || name.isEmpty()) {
            return;
        }
        String fileName = name.startsWith("musicUrl/") ? name.substring("musicUrl/".length()) : name;
        if (fileName.contains("/") || fileName.contains("\\")) {
            log.warn("拒绝删除音乐目录之外的文件：{}", name);
            return;
        }
        File file = new File(new File(mediaMusicDir).getAbsoluteFile(), fileName);
        if (file.isFile() && file.exists() && !file.delete()) {
            log.warn("删除音乐文件失败：{}", file.getPath());
        }
    }

    /** 音乐音频上传：仅允许 mp3/flac/wav/m4a/aac/ogg，单文件不超过 200MB，落 media/music */
    private String saveMusicFile(MultipartFile file, String ext, String mime, String original,
                                 boolean register, String storeType) throws IOException {
        if (!MUSIC_URL_EXT.contains(ext)) {
            throw new ApiException("音乐文件仅支持 mp3、flac、wav、m4a、aac、ogg 格式！");
        }
        boolean mimeOk = mime.isEmpty() || mime.startsWith("audio/") || "application/octet-stream".equals(mime);
        if (!mimeOk) {
            throw new ApiException("音乐文件类型不正确！");
        }
        if (file.getSize() > MUSIC_URL_MAX_BYTES) {
            throw new ApiException("音乐文件不能超过 200MB！");
        }
        File dir = ensureUploadDir(mediaMusicDir);
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + ext;
        file.transferTo(new File(dir, fileName));
        String url = mediaMusicUrlBase() + "/" + fileName;
        if (register) {
            registerMediaFile(url, TYPE_MUSIC_URL + "/" + fileName, original, file.getSize(), mime,
                    TYPE_MUSIC_URL, storeType);
        }
        return url;
    }

    /** 确保目录存在（上传目录由配置指定，缺失时自动创建） */
    private File ensureUploadDir(String path) {
        File dir = new File(path).getAbsoluteFile();
        if (!dir.exists() && !dir.mkdirs() && !dir.exists()) {
            throw new ApiException("上传目录创建失败，请检查服务器权限！");
        }
        return dir;
    }

    /** 音乐访问前缀：去掉末尾斜杠，避免出现双斜杠 */
    private String mediaMusicUrlBase() {
        String prefix = mediaMusicUrlPrefix == null ? "" : mediaMusicUrlPrefix.trim();
        while (prefix.endsWith("/")) {
            prefix = prefix.substring(0, prefix.length() - 1);
        }
        return prefix;
    }

    /** 登记音乐文件资源记录（仅在 register=true 时调用） */
    private void registerMediaFile(String url, String name, String original, long size, String mime,
                                   String folder, String storeType) {
        ResourceInfo resource = new ResourceInfo();
        resource.setPath(url);
        resource.setName(name);
        resource.setOriginalName(original);
        resource.setSize(size);
        resource.setMimeType(mime);
        resource.setType(folder);
        resource.setStoreType(storeType);
        resource.setStatus(true);
        resource.setCreateTime(new Date());
        resourceMapper.insert(resource);
    }

    private String strVal(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private long longVal(Object value, long def) {
        if (value == null) return def;
        if (value instanceof Number) return ((Number) value).longValue();
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (Exception e) {
            return def;
        }
    }

    /** 图片内容摘要缓存条目 */
    private static class DigestEntry {
        private final long lastModified;
        private final long size;
        private final String digest;

        private DigestEntry(long lastModified, long size, String digest) {
            this.lastModified = lastModified;
            this.size = size;
            this.digest = digest;
        }
    }
}
