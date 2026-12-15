package com.vates.server.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.util.Date;

@TableName("web_info")
public class WebInfo {

    /** 单行记录，id 固定为 1 */
    @TableId(type = IdType.INPUT)
    private Long id;
    private String webName;
    private String webTitle;
    /** 浏览器标签页标题，与站点名称独立配置；为空时前端回退站点名称 */
    private String tabTitle;
    private String description;
    /** 关于页「正在关注」的一句话简介 */
    private String interestDesc;
    /** 关于页「正在关注」标签，逗号/顿号分隔 */
    private String interestTags;
    /** 关于页 README 卡片：引言、关于我、关于本站、技术栈 */
    private String readmeQuote;
    private String readmeAboutMe;
    private String readmeAboutSite;
    private String readmeTech;
    /** 关于页 README 面板：meta 文案、Markdown 正文 */
    private String readmeMeta;
    private String readmeMarkdown;
    /** 关于页 README 面板：作者悬浮卡的头像、名字、角色、简介 */
    private String readmeAuthorAvatar;
    private String readmeAuthorName;
    private String readmeAuthorRole;
    private String readmeAuthorBio;
    /** 关于页「技术轨迹」：标签（逗号/顿号分隔）与底部备注 */
    private String techStack;
    private String techNote;
    /** 关于页个人卡片：身份行、简介、状态文案 */
    private String profileHandle;
    private String profileLead;
    private String profileStatus;
    private String notices;
    private String randomCover;
    /** 站点随机背景图（资源管理 type=randomBackground 的已启用资源），仅接口返回，不入库 */
    @TableField(exist = false)
    private String randomBackground;
    private String randomAvatar;
    private String randomName;
    private String footer;
    private String backgroundImage;
    private String avatar;
    /** 站点 LOGO：仅用于顶栏图片；与站点头像（avatar）独立存储，为空时顶栏回退文字站名 */
    private String logo;
    private String defaultStoreType;
    private String wechat;
    /** 打赏微信收款码；wechat 专用于联系方式（社交入口）的微信二维码 */
    private String wechatReward;
    private String alipay;
    private String qq;
    private String github;
    private String gitee;
    private String email;
    private String bilibili;
    private Boolean status;
    private Date createTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getWebName() { return webName; }
    public void setWebName(String webName) { this.webName = webName; }
    public String getWebTitle() { return webTitle; }
    public void setWebTitle(String webTitle) { this.webTitle = webTitle; }
    public String getTabTitle() { return tabTitle; }
    public void setTabTitle(String tabTitle) { this.tabTitle = tabTitle; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getInterestDesc() { return interestDesc; }
    public void setInterestDesc(String interestDesc) { this.interestDesc = interestDesc; }
    public String getInterestTags() { return interestTags; }
    public void setInterestTags(String interestTags) { this.interestTags = interestTags; }
    public String getReadmeQuote() { return readmeQuote; }
    public void setReadmeQuote(String readmeQuote) { this.readmeQuote = readmeQuote; }
    public String getReadmeAboutMe() { return readmeAboutMe; }
    public void setReadmeAboutMe(String readmeAboutMe) { this.readmeAboutMe = readmeAboutMe; }
    public String getReadmeAboutSite() { return readmeAboutSite; }
    public void setReadmeAboutSite(String readmeAboutSite) { this.readmeAboutSite = readmeAboutSite; }
    public String getReadmeTech() { return readmeTech; }
    public void setReadmeTech(String readmeTech) { this.readmeTech = readmeTech; }
    public String getReadmeMeta() { return readmeMeta; }
    public void setReadmeMeta(String readmeMeta) { this.readmeMeta = readmeMeta; }
    public String getReadmeMarkdown() { return readmeMarkdown; }
    public void setReadmeMarkdown(String readmeMarkdown) { this.readmeMarkdown = readmeMarkdown; }
    public String getReadmeAuthorAvatar() { return readmeAuthorAvatar; }
    public void setReadmeAuthorAvatar(String readmeAuthorAvatar) { this.readmeAuthorAvatar = readmeAuthorAvatar; }
    public String getReadmeAuthorName() { return readmeAuthorName; }
    public void setReadmeAuthorName(String readmeAuthorName) { this.readmeAuthorName = readmeAuthorName; }
    public String getReadmeAuthorRole() { return readmeAuthorRole; }
    public void setReadmeAuthorRole(String readmeAuthorRole) { this.readmeAuthorRole = readmeAuthorRole; }
    public String getReadmeAuthorBio() { return readmeAuthorBio; }
    public void setReadmeAuthorBio(String readmeAuthorBio) { this.readmeAuthorBio = readmeAuthorBio; }
    public String getTechStack() { return techStack; }
    public void setTechStack(String techStack) { this.techStack = techStack; }
    public String getTechNote() { return techNote; }
    public void setTechNote(String techNote) { this.techNote = techNote; }
    public String getProfileHandle() { return profileHandle; }
    public void setProfileHandle(String profileHandle) { this.profileHandle = profileHandle; }
    public String getProfileLead() { return profileLead; }
    public void setProfileLead(String profileLead) { this.profileLead = profileLead; }
    public String getProfileStatus() { return profileStatus; }
    public void setProfileStatus(String profileStatus) { this.profileStatus = profileStatus; }
    public String getNotices() { return notices; }
    public void setNotices(String notices) { this.notices = notices; }
    public String getRandomCover() { return randomCover; }
    public void setRandomCover(String randomCover) { this.randomCover = randomCover; }
    public String getRandomBackground() { return randomBackground; }
    public void setRandomBackground(String randomBackground) { this.randomBackground = randomBackground; }
    public String getRandomAvatar() { return randomAvatar; }
    public void setRandomAvatar(String randomAvatar) { this.randomAvatar = randomAvatar; }
    public String getRandomName() { return randomName; }
    public void setRandomName(String randomName) { this.randomName = randomName; }
    public String getFooter() { return footer; }
    public void setFooter(String footer) { this.footer = footer; }
    public String getBackgroundImage() { return backgroundImage; }
    public void setBackgroundImage(String backgroundImage) { this.backgroundImage = backgroundImage; }
    public String getAvatar() { return avatar; }
    public void setAvatar(String avatar) { this.avatar = avatar; }
    public String getLogo() { return logo; }
    public void setLogo(String logo) { this.logo = logo; }
    public String getDefaultStoreType() { return defaultStoreType; }
    public void setDefaultStoreType(String defaultStoreType) { this.defaultStoreType = defaultStoreType; }
    public String getWechat() { return wechat; }
    public void setWechat(String wechat) { this.wechat = wechat; }
    public String getWechatReward() { return wechatReward; }
    public void setWechatReward(String wechatReward) { this.wechatReward = wechatReward; }
    public String getAlipay() { return alipay; }
    public void setAlipay(String alipay) { this.alipay = alipay; }
    public String getQq() { return qq; }
    public void setQq(String qq) { this.qq = qq; }
    public String getGithub() { return github; }
    public void setGithub(String github) { this.github = github; }
    public String getGitee() { return gitee; }
    public void setGitee(String gitee) { this.gitee = gitee; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getBilibili() { return bilibili; }
    public void setBilibili(String bilibili) { this.bilibili = bilibili; }
    public Boolean getStatus() { return status; }
    public void setStatus(Boolean status) { this.status = status; }
    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }
}
