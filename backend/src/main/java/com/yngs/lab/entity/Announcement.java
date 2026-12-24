package com.yngs.lab.entity;

import com.baomidou.mybatisplus.annotation.TableName;

/** 公告/通知（表 announcement） */
@TableName("announcement")
public class Announcement extends BaseEntity {

    private String title;
    private String content;
    private Long publisherId;
    private Integer pinned;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Long getPublisherId() { return publisherId; }
    public void setPublisherId(Long publisherId) { this.publisherId = publisherId; }
    public Integer getPinned() { return pinned; }
    public void setPinned(Integer pinned) { this.pinned = pinned; }
}
