package com.yngs.lab.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.yngs.lab.dto.AnnouncementRequest;
import com.yngs.lab.vo.AnnouncementVO;

/** 公告服务：发布限管理员；编辑/删除限发布人本人或系统管理员。 */
public interface AnnouncementService {

    IPage<AnnouncementVO> page(long page, long size, String keyword);

    AnnouncementVO create(AnnouncementRequest request);

    AnnouncementVO update(Long id, AnnouncementRequest request);

    void delete(Long id);
}
