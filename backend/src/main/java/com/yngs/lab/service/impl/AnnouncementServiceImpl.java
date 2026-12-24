package com.yngs.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yngs.lab.common.BusinessException;
import com.yngs.lab.common.PageHelper;
import com.yngs.lab.dto.AnnouncementRequest;
import com.yngs.lab.entity.Announcement;
import com.yngs.lab.mapper.AnnouncementMapper;
import com.yngs.lab.security.CurrentUser;
import com.yngs.lab.service.AnnouncementService;
import com.yngs.lab.service.OperationLogService;
import com.yngs.lab.service.PermissionHelper;
import com.yngs.lab.service.VoSupport;
import com.yngs.lab.vo.AnnouncementVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 公告实现：置顶优先、时间倒序。 */
@Service
public class AnnouncementServiceImpl implements AnnouncementService {

    private final AnnouncementMapper announcementMapper;
    private final PermissionHelper permissionHelper;
    private final OperationLogService operationLogService;
    private final VoSupport voSupport;

    public AnnouncementServiceImpl(AnnouncementMapper announcementMapper, PermissionHelper permissionHelper,
                                   OperationLogService operationLogService, VoSupport voSupport) {
        this.announcementMapper = announcementMapper;
        this.permissionHelper = permissionHelper;
        this.operationLogService = operationLogService;
        this.voSupport = voSupport;
    }

    @Override
    public IPage<AnnouncementVO> page(long page, long size, String keyword) {
        permissionHelper.current();
        LambdaQueryWrapper<Announcement> wrapper = new LambdaQueryWrapper<Announcement>()
                .and(keyword != null && !keyword.isBlank(), w -> w
                        .like(Announcement::getTitle, keyword.trim())
                        .or().like(Announcement::getContent, keyword.trim()))
                .orderByDesc(Announcement::getPinned)
                .orderByDesc(Announcement::getCreatedAt)
                .orderByDesc(Announcement::getId);
        Page<Announcement> result = announcementMapper.selectPage(PageHelper.of(page, size), wrapper);
        return PageHelper.convert(result, voSupport.toAnnouncementVOs(result.getRecords()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AnnouncementVO create(AnnouncementRequest request) {
        CurrentUser user = permissionHelper.current();
        permissionHelper.requireAdmin();
        Announcement announcement = new Announcement();
        announcement.setTitle(request.title().trim());
        announcement.setContent(request.content());
        announcement.setPublisherId(user.id());
        announcement.setPinned(request.pinned() != null && request.pinned() == 1 ? 1 : 0);
        announcementMapper.insert(announcement);
        operationLogService.log("ANNOUNCEMENT_CREATE", "announcement", announcement.getId(),
                "发布公告：" + announcement.getTitle());
        return voSupport.toAnnouncementVOs(List.of(announcement)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AnnouncementVO update(Long id, AnnouncementRequest request) {
        Announcement announcement = requireAnnouncement(id);
        assertCanModify(announcement);
        announcement.setTitle(request.title().trim());
        announcement.setContent(request.content());
        if (request.pinned() != null) {
            announcement.setPinned(request.pinned() == 1 ? 1 : 0);
        }
        announcementMapper.updateById(announcement);
        operationLogService.log("ANNOUNCEMENT_UPDATE", "announcement", id,
                "编辑公告：" + announcement.getTitle());
        return voSupport.toAnnouncementVOs(List.of(announcement)).get(0);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        Announcement announcement = requireAnnouncement(id);
        assertCanModify(announcement);
        announcementMapper.deleteById(id);
        operationLogService.log("ANNOUNCEMENT_DELETE", "announcement", id,
                "删除公告：" + announcement.getTitle());
    }

    private Announcement requireAnnouncement(Long id) {
        Announcement announcement = announcementMapper.selectById(id);
        if (announcement == null) throw BusinessException.notFound("公告不存在");
        return announcement;
    }

    private void assertCanModify(Announcement announcement) {
        CurrentUser user = permissionHelper.current();
        if (user.isSystemAdmin() || user.id().equals(announcement.getPublisherId())) {
            return;
        }
        throw BusinessException.forbidden("仅发布人或系统管理员可修改/删除该公告");
    }
}
