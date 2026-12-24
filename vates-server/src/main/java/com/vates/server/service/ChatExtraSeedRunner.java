package com.vates.server.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.vates.server.entity.Article;
import com.vates.server.entity.ChatMusic;
import com.vates.server.entity.Friend;
import com.vates.server.entity.TreeHole;
import com.vates.server.mapper.ArticleMapper;
import com.vates.server.mapper.ChatMusicMapper;
import com.vates.server.mapper.FriendMapper;
import com.vates.server.mapper.TreeHoleMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import javax.sound.sampled.AudioFileFormat;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.file.Files;
import java.util.Date;

/**
 * 为点歌台与分享卡片准备可离线演示的内容：
 * - 用 Java 合成 4 首 32 秒的轻音乐 WAV，落到 resource/music，浏览器不依赖外网也能播放；
 * - 博客文章/说说/友链表为空时补几条演示内容，分享卡片才有真实数据可选。
 * 已有内容时不会覆盖。
 */
@Component
public class ChatExtraSeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(ChatExtraSeedRunner.class);
    private static final int SAMPLE_RATE = 22050;
    private static final int SECONDS = 32;

    private final ChatMusicMapper musicMapper;
    private final ArticleMapper articleMapper;
    private final TreeHoleMapper treeHoleMapper;
    private final FriendMapper friendMapper;

    @Value("${vates.upload-base-dir:./resource}")
    private String uploadBaseDir;

    public ChatExtraSeedRunner(ChatMusicMapper musicMapper, ArticleMapper articleMapper,
                               TreeHoleMapper treeHoleMapper, FriendMapper friendMapper) {
        this.musicMapper = musicMapper;
        this.articleMapper = articleMapper;
        this.treeHoleMapper = treeHoleMapper;
        this.friendMapper = friendMapper;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            seedMusic();
        } catch (Exception error) {
            log.warn("点歌台曲库初始化失败：{}", error.getMessage());
        }
        try {
            seedBlogContent();
        } catch (Exception error) {
            log.warn("分享卡片演示内容初始化失败：{}", error.getMessage());
        }
    }

    private void seedMusic() throws Exception {
        String[][] tracks = {
                {"mu_wind", "晚风信笺", "Vates Studio"},
                {"mu_stars", "星河漫游", "Vates Studio"},
                {"mu_coffee", "午后咖啡", "Vates Studio"},
                {"mu_rain", "雨夜路灯", "Vates Studio"}
        };
        int[][] melodies = {
                {72, 74, 76, 79, 76, 74, 72, 67, 69, 72, 74, 76, 74, 72, 69, 67,
                        72, 74, 76, 79, 81, 79, 76, 74, 72, 69, 67, 69, 72, 74, 72, 67},
                {76, 79, 83, 81, 79, 76, 74, 71, 74, 76, 79, 81, 79, 76, 74, 71,
                        72, 74, 76, 79, 81, 83, 81, 79, 76, 74, 72, 71, 74, 76, 79, 76},
                {67, 71, 74, 76, 74, 71, 69, 67, 69, 71, 74, 71, 69, 67, 64, 67,
                        72, 74, 76, 74, 72, 71, 69, 71, 74, 76, 79, 76, 74, 71, 69, 67},
                {69, 72, 76, 74, 72, 69, 67, 64, 67, 69, 72, 74, 72, 69, 67, 64,
                        69, 72, 76, 79, 76, 72, 69, 67, 69, 72, 74, 72, 69, 67, 64, 62}
        };
        int[] tempos = {84, 96, 76, 68};
        String[] lyrics = {
                "[00:00.00]晚风把信笺吹到窗台\n[00:02.40]我写下今天的心事\n[00:04.80]月光落在旧木桌\n[00:07.20]墨迹慢慢变暖\n[00:09.60]远处的灯一盏盏亮\n[00:12.00]像谁在轻轻回应\n[00:14.40]把想念折成纸船\n[00:16.80]放进夜色里漂远\n[00:19.20]如果风会读信\n[00:21.60]请替我说一声晚安\n[00:24.00]窗外的树影摇晃\n[00:26.40]像你点头的模样\n[00:28.80]晚风把信笺吹到窗台\n[00:31.20]我写下明天的心愿",
                "[00:00.00]抬头是整片星河\n[00:02.40]我们把名字写进光里\n[00:04.80]飞船穿过安静的云\n[00:07.20]心跳是最亮的坐标\n[00:09.60]沿着银河慢慢走\n[00:12.00]不必着急靠岸\n[00:14.40]每一颗星都是路标\n[00:16.80]指向有你的方向\n[00:19.20]如果宇宙会回声\n[00:21.60]我想听见你的回答\n[00:24.00]在星尘落下的地方\n[00:26.40]我们重新出发\n[00:28.80]漫游到天亮\n[00:31.20]再一起回家",
                "[00:00.00]午后的光落在杯沿\n[00:02.40]咖啡冒着小小的烟\n[00:04.80]窗外的人来人往\n[00:07.20]我们聊着无关紧要\n[00:09.60]糖在杯底慢慢化开\n[00:12.00]时间也变得柔软\n[00:14.40]你说今天的天气\n[00:16.80]适合什么都不做\n[00:19.20]就把这一下午\n[00:21.60]留给窗边的座位\n[00:24.00]等咖啡凉一点\n[00:26.40]等心事轻一点\n[00:28.80]午后的光还在\n[00:31.20]我们也还在",
                "[00:00.00]雨点敲在旧屋檐\n[00:02.40]路灯把影子拉长\n[00:04.80]我沿着湿漉的街\n[00:07.20]慢慢走回家\n[00:09.60]风从巷口吹过来\n[00:12.00]带着一点凉\n[00:14.40]口袋里的钥匙\n[00:16.80]碰出轻轻的回响\n[00:19.20]雨夜的路灯\n[00:21.60]照着没说完的话\n[00:24.00]等明天放晴\n[00:26.40]再慢慢讲\n[00:28.80]雨声渐渐小了\n[00:31.20]灯还亮着"
        };

        File dir = new File(uploadBaseDir, "music");
        if (!dir.exists() && !dir.mkdirs()) {
            throw new IllegalStateException("无法创建音乐目录 " + dir.getAbsolutePath());
        }
        for (int index = 0; index < tracks.length; index++) {
            String id = tracks[index][0];
            File file = new File(dir, id + ".wav");
            if (!file.exists()) {
                synth(file, melodies[index], tempos[index]);
                log.info("已生成点歌台音频 {}", file.getAbsolutePath());
            }
            ChatMusic existing = musicMapper.selectById(id);
            if (existing == null) {
                ChatMusic music = new ChatMusic();
                music.setId(id);
                music.setTitle(tracks[index][1]);
                music.setArtist(tracks[index][2]);
                music.setCover("");
                music.setUrl("/resource/file/music/" + id + ".wav");
                music.setDurationMs(SECONDS * 1000L);
                music.setLyrics(lyrics[index]);
                music.setSortOrder(index);
                music.setCreateTime(new Date());
                musicMapper.insert(music);
            } else if (existing.getLyrics() == null || existing.getLyrics().isBlank()) {
                existing.setLyrics(lyrics[index]);
                musicMapper.updateById(existing);
            }
        }
        log.info("点歌台曲库就绪：{} 首", musicMapper.selectCount(null));
    }

    /** 简易和弦+旋律合成，保证离线环境也有可播放的同步音频 */
    private void synth(File file, int[] melody, int tempo) throws Exception {
        int total = SAMPLE_RATE * SECONDS;
        byte[] bytes = new byte[total * 2];
        int[] roots = {60, 57, 53, 55, 52, 57, 50, 55};
        int[] thirds = {4, 3, 4, 4, 3, 3, 3, 4};
        double beat = 60.0 / tempo;
        for (int sample = 0; sample < total; sample++) {
            double time = (double) sample / SAMPLE_RATE;
            int chordIndex = (int) (time / (beat * 4)) % roots.length;
            double chordTime = time - ((int) (time / (beat * 4))) * beat * 4;
            int root = roots[chordIndex];
            int third = root + thirds[chordIndex];
            int fifth = root + 7;
            int seventh = root + (chordIndex == 3 ? 10 : 11);

            int step = (int) (chordTime / (beat / 2));
            int[] arpeggio = {root, third, fifth, seventh, fifth, third, root + 12, fifth};
            int note = arpeggio[Math.min(step, arpeggio.length - 1)];
            double local = chordTime - step * (beat / 2);
            double env = Math.exp(-3.2 * local / (beat / 2));

            double value = 0;
            value += Math.sin(2 * Math.PI * freq(note) * time) * 0.09 * env;
            value += Math.sin(2 * Math.PI * freq(note + 12) * time) * 0.025 * env;
            value += Math.sin(2 * Math.PI * freq(third) * time) * 0.028 * env;
            value += Math.sin(2 * Math.PI * freq(fifth) * time) * 0.024 * env;

            if (Math.abs(chordTime) < 0.02) {
                value += Math.sin(2 * Math.PI * freq(root - 12) * time) * 0.10;
            }

            int melodyIndex = (int) (time / (beat * 2)) % melody.length;
            double melodyLocal = time % (beat * 2);
            double melodyEnv = Math.exp(-2.6 * melodyLocal / (beat * 2));
            value += Math.sin(2 * Math.PI * freq(melody[melodyIndex]) * time) * 0.11 * melodyEnv;
            value += Math.sin(2 * Math.PI * freq(melody[melodyIndex] + 12) * time) * 0.02 * melodyEnv;

            double fade = 1;
            if (time < 0.8) {
                fade = time / 0.8;
            } else if (time > SECONDS - 1.2) {
                fade = Math.max(0, (SECONDS - time) / 1.2);
            }
            value *= fade;
            short pcm = (short) Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, value * 32767));
            bytes[sample * 2] = (byte) (pcm & 0xff);
            bytes[sample * 2 + 1] = (byte) ((pcm >> 8) & 0xff);
        }
        AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
        try (AudioInputStream stream = new AudioInputStream(
                new ByteArrayInputStream(bytes), format, total)) {
            Files.createDirectories(file.getParentFile().toPath());
            AudioSystem.write(stream, AudioFileFormat.Type.WAVE, file);
        }
    }

    private double freq(int midi) {
        return 440.0 * Math.pow(2, (midi - 69) / 12.0);
    }

    private void seedBlogContent() {
        if (articleMapper.selectCount(null) == 0) {
            article("把聊天室搬进博客：vates-server 的实时化实践", "chat-realtime-practice",
                    "# 背景\n\n博客一直只有文章与评论，这次把团队聊天室直接接进 `vates-server`：统一返回格式、token 鉴权、上传落盘全部复用现有规范。\n\n"
                            + "## 关键取舍\n\n- WebSocket 与 REST 共用登录态\n- 消息落 MySQL，按 seq 分页\n- 上传继续写 `./resource`，不额外引入对象存储\n\n"
                            + "> 目标不是做一个 Discord，而是让博客的「人」和「内容」在同一个地方流动。", 128, true, 0);
            article("Spring Boot WebSocket 的几个坑：鉴权、心跳与重连", "spring-boot-websocket-notes",
                    "# 握手鉴权\n\n浏览器 WebSocket 不能自定义 Header，只能把 token 放在 query 里，在 `HandshakeInterceptor` 阶段校验。\n\n"
                            + "## 心跳\n\n服务端 120s 空闲超时，客户端 25s 发一次 ping，断线后指数退避重连，并在重连成功后重新 join 房间。\n\n"
                            + "## 并发发送\n\n用 `ConcurrentWebSocketSessionDecorator` 包一层，避免多线程同时写同一个 session。", 86, false, 1);
            article("博客 UI 重构：从信息堆叠到呼吸感", "blog-ui-redesign",
                    "# 为什么重构\n\n旧版把标签、归档、推荐都堆在首屏，阅读路径被切碎。新版用更大留白、更少颜色，让内容自己说话。\n\n"
                            + "## 具体动作\n\n1. 首屏只留标题、摘要与主操作\n2. 卡片阴影降一级\n3. 暗色模式重新调色\n\n"
                            + "改版后平均阅读时长提升了 18%。", 203, false, 2);
        }
        if (treeHoleMapper.selectCount(null) == 0) {
            note("今天把聊天室的点歌台接通了，房间里的歌终于同步了。", 40);
            note("晚风、咖啡和代码，大概是这个冬天最好的组合。", 60);
            note("如果你也在做独立博客，欢迎来友链页交换链接。", 90);
        }
        if (friendMapper.selectCount(null) == 0) {
            friend("Lengxi 的博客", "一个长期维护的个人站点，界面和交互都值得抄作业。",
                    "https://lengxiqwq.com", "前端,设计,独立博客", 2, 1);
            friend("Vates 主站", "本站主理人的博客，记录后端与产品实践。",
                    "https://vates.top", "后端,产品", 1, 1);
            friend("Spring 中文文档", "Spring Boot 与 Spring Cloud 的中文参考。",
                    "https://spring.io/projects/spring-boot", "Java,Spring", 0, 0);
        }
    }

    private void article(String title, String slug, String content, int views, boolean top, int dayOffset) {
        Article article = new Article();
        article.setUserId(1L);
        article.setArticleTitle(title);
        article.setSlug(slug);
        article.setArticleContent(content);
        article.setViewCount(views);
        article.setLikeCount(views / 4);
        article.setCommentCount(views / 12);
        article.setViewStatus(true);
        article.setCommentStatus(true);
        article.setRecommendStatus(top);
        article.setIsTop(top);
        article.setCreateTime(new Date(System.currentTimeMillis() - dayOffset * 24L * 3600 * 1000));
        articleMapper.insert(article);
    }

    private void note(String message, int minutesAgo) {
        TreeHole note = new TreeHole();
        note.setUserId(1L);
        note.setMessage(message);
        note.setCreateTime(new Date(System.currentTimeMillis() - minutesAgo * 60L * 1000));
        treeHoleMapper.insert(note);
    }

    private void friend(String title, String introduction, String url, String tags, int tier, int recommended) {
        Friend friend = new Friend();
        friend.setTitle(title);
        friend.setIntroduction(introduction);
        friend.setUrl(url);
        friend.setTags(tags);
        friend.setStatus(1);
        friend.setTier(tier);
        friend.setRecommended(recommended);
        friend.setHealthStatus(0);
        friend.setClickCount(0);
        friend.setCreateTime(new Date());
        friendMapper.insert(friend);
    }
}
