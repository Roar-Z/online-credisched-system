package com.course.entity;

/**
 * 通知公告实体 —— 对应数据库 notice 表
 * 管理员发布教务通知（可按可见范围面向全体 / 仅学生 / 仅教师），
 * 教师可向本人授课班级的学生发送通知；扩展属性存放在 notice_meta 表。
 */
public class Notice {
    private long id;
    private String title;
    private String content;
    private String publisherUsername;
    private String publisher;
    private String createTime;
    private String updateTime;
    /** 扩展信息：1 已发布 / 0 草稿（notice_meta） */
    private String status = "1";
    private boolean pinned;
    /** 当前登录人是否已读 */
    private boolean read;
    /** 已读人数（管理员查看） */
    private int readCount;
    /** 可见范围：all 全体师生 / student 仅学生 / teacher 仅教师（notice_meta） */
    private String audience = "all";
    /** 教师发给班级时的班级组织 ID，为空表示按 audience 范围（notice_meta） */
    private Long targetOrgId;
    /** 班级名称（关联 org_unit 展示用） */
    private String targetOrgName;
    /** 过期时间（yyyy-MM-dd HH:mm，notice_meta.expire_at），为空表示长期有效 */
    private String expireAt;
    /** 是否已撤回（notice_meta.recalled）：撤回后接收端不再展示、不计未读，发布端仍可见并标注「已撤回」 */
    private boolean recalled;
    /** 撤回时间（notice_meta.recalled_at） */
    private String recalledAt;
    /** 通知类型（notice_meta.notice_type）：normal 人工公告 / system 系统变更通知（不进公告管理与「我发布的」） */
    private String noticeType = "normal";
    /** 系统通知的收件人数（仅发送时用于提示，非数据库字段） */
    private int recipientCount;

    public Notice() {
    }

    /** 系统通知：系统因业务操作自动产生，区别于人工发布的公告 */
    public boolean isSystem() {
        return "system".equals(noticeType);
    }

    public String getNoticeType() {
        return noticeType;
    }

    public void setNoticeType(String noticeType) {
        this.noticeType = noticeType == null || noticeType.trim().isEmpty() ? "normal" : noticeType.trim();
    }

    public int getRecipientCount() {
        return recipientCount;
    }

    public void setRecipientCount(int recipientCount) {
        this.recipientCount = recipientCount;
    }

    /** 可见范围文案：系统通知显示「系统通知」，班级通知显示班级名称，其余按 audience 显示 */
    public String getAudienceLabel() {
        if (isSystem()) {
            return "系统通知";
        }
        if (targetOrgId != null) {
            return targetOrgName == null || targetOrgName.trim().isEmpty() ? "班级通知" : targetOrgName;
        }
        if ("student".equals(audience)) {
            return "仅学生";
        }
        if ("teacher".equals(audience)) {
            return "仅教师";
        }
        return "全体师生";
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getPublisherUsername() {
        return publisherUsername;
    }

    public void setPublisherUsername(String publisherUsername) {
        this.publisherUsername = publisherUsername;
    }

    public String getPublisher() {
        return publisher;
    }

    public void setPublisher(String publisher) {
        this.publisher = publisher;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }

    public String getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(String updateTime) {
        this.updateTime = updateTime;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isPinned() {
        return pinned;
    }

    public void setPinned(boolean pinned) {
        this.pinned = pinned;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public int getReadCount() {
        return readCount;
    }

    public void setReadCount(int readCount) {
        this.readCount = readCount;
    }

    public String getAudience() {
        return audience;
    }

    public void setAudience(String audience) {
        this.audience = audience == null || audience.trim().isEmpty() ? "all" : audience;
    }

    public Long getTargetOrgId() {
        return targetOrgId;
    }

    public void setTargetOrgId(Long targetOrgId) {
        this.targetOrgId = targetOrgId;
    }

    public String getTargetOrgName() {
        return targetOrgName;
    }

    public void setTargetOrgName(String targetOrgName) {
        this.targetOrgName = targetOrgName;
    }

    public String getExpireAt() {
        return expireAt;
    }

    public void setExpireAt(String expireAt) {
        this.expireAt = expireAt == null || expireAt.trim().isEmpty() ? null : expireAt.trim();
    }

    /** 是否已过期：设置了过期时间且已到期 */
    public boolean isExpired() {
        if (expireAt == null || expireAt.isEmpty()) {
            return false;
        }
        String now = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(new java.util.Date());
        return expireAt.compareTo(now) <= 0;
    }

    /** 供 datetime-local 输入框回填（yyyy-MM-ddTHH:mm） */
    public String getExpireInput() {
        return expireAt == null ? "" : expireAt.replace(' ', 'T');
    }

    public boolean isRecalled() {
        return recalled;
    }

    public void setRecalled(boolean recalled) {
        this.recalled = recalled;
    }

    public String getRecalledAt() {
        return recalledAt;
    }

    public void setRecalledAt(String recalledAt) {
        this.recalledAt = recalledAt == null || recalledAt.trim().isEmpty() ? null : recalledAt.trim();
    }
}
