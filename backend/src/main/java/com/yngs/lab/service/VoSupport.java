package com.yngs.lab.service;

import com.yngs.lab.common.enums.BorrowStatus;
import com.yngs.lab.common.enums.DeviceStatus;
import com.yngs.lab.common.enums.RepairStatus;
import com.yngs.lab.entity.Announcement;
import com.yngs.lab.entity.BorrowRecord;
import com.yngs.lab.entity.Consumable;
import com.yngs.lab.entity.ConsumableFlow;
import com.yngs.lab.entity.Equipment;
import com.yngs.lab.entity.Laboratory;
import com.yngs.lab.entity.OperationLog;
import com.yngs.lab.entity.RepairRecord;
import com.yngs.lab.entity.Role;
import com.yngs.lab.entity.User;
import com.yngs.lab.common.BorrowRules;
import com.yngs.lab.mapper.ConsumableMapper;
import com.yngs.lab.mapper.EquipmentMapper;
import com.yngs.lab.mapper.LaboratoryMapper;
import com.yngs.lab.mapper.RoleMapper;
import com.yngs.lab.mapper.UserMapper;
import com.yngs.lab.vo.AnnouncementVO;
import com.yngs.lab.vo.BorrowVO;
import com.yngs.lab.vo.ConsumableFlowVO;
import com.yngs.lab.vo.ConsumableVO;
import com.yngs.lab.vo.EquipmentVO;
import com.yngs.lab.vo.LaboratoryVO;
import com.yngs.lab.vo.OperationLogVO;
import com.yngs.lab.vo.RepairVO;
import com.yngs.lab.vo.RoleVO;
import com.yngs.lab.vo.UserVO;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/** 实体 → VO 转换与名称批量补全（避免 N+1 查询）。VO 不含 password_hash 等敏感字段。 */
@Component
public class VoSupport {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final LaboratoryMapper laboratoryMapper;
    private final EquipmentMapper equipmentMapper;
    private final ConsumableMapper consumableMapper;

    public VoSupport(UserMapper userMapper, RoleMapper roleMapper, LaboratoryMapper laboratoryMapper,
                     EquipmentMapper equipmentMapper, ConsumableMapper consumableMapper) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.laboratoryMapper = laboratoryMapper;
        this.equipmentMapper = equipmentMapper;
        this.consumableMapper = consumableMapper;
    }

    public Map<Long, String> userNames(Collection<Long> ids) {
        Map<Long, String> map = new HashMap<>();
        List<Long> distinct = distinctIds(ids);
        if (distinct.isEmpty()) return map;
        for (User u : userMapper.selectBatchIds(distinct)) {
            map.put(u.getId(), u.getRealName() != null && !u.getRealName().isBlank()
                    ? u.getRealName() : u.getUsername());
        }
        return map;
    }

    public Map<Long, String> labNames(Collection<Long> ids) {
        Map<Long, String> map = new HashMap<>();
        List<Long> distinct = distinctIds(ids);
        if (distinct.isEmpty()) return map;
        for (Laboratory lab : laboratoryMapper.selectBatchIds(distinct)) {
            map.put(lab.getId(), lab.getName());
        }
        return map;
    }

    public Map<Long, Equipment> equipmentMap(Collection<Long> ids) {
        Map<Long, Equipment> map = new HashMap<>();
        List<Long> distinct = distinctIds(ids);
        if (distinct.isEmpty()) return map;
        for (Equipment e : equipmentMapper.selectBatchIds(distinct)) {
            map.put(e.getId(), e);
        }
        return map;
    }

    public Map<Long, Role> roleMap(Collection<Long> ids) {
        Map<Long, Role> map = new HashMap<>();
        List<Long> distinct = distinctIds(ids);
        if (distinct.isEmpty()) return map;
        for (Role r : roleMapper.selectBatchIds(distinct)) {
            map.put(r.getId(), r);
        }
        return map;
    }

    private List<Long> distinctIds(Collection<Long> ids) {
        if (ids == null) return List.of();
        return ids.stream().filter(Objects::nonNull).distinct().toList();
    }

    public UserVO toUserVO(User u, Role role) {
        return new UserVO(u.getId(), u.getUsername(), u.getRealName(), u.getPhone(), u.getEmail(),
                u.getRoleId(), role != null ? role.getCode() : null,
                role != null ? role.getName() : null, u.getStatus(), u.getCreatedAt());
    }

    public List<UserVO> toUserVOs(List<User> users) {
        Map<Long, Role> roles = roleMap(users.stream().map(User::getRoleId).collect(Collectors.toSet()));
        return users.stream().map(u -> toUserVO(u, roles.get(u.getRoleId()))).toList();
    }

    public RoleVO toRoleVO(Role r) {
        return new RoleVO(r.getId(), r.getCode(), r.getName(), r.getRemark());
    }

    public LaboratoryVO toLaboratoryVO(Laboratory lab, String adminName, long equipmentCount) {
        return new LaboratoryVO(lab.getId(), lab.getName(), lab.getLocation(), lab.getAdminId(),
                adminName, lab.getDescription(), lab.getStatus(), equipmentCount, lab.getCreatedAt());
    }

    public EquipmentVO toEquipmentVO(Equipment e, String labName) {
        return new EquipmentVO(e.getId(), e.getCode(), e.getName(), e.getCategory(), e.getBrand(),
                e.getModel(), e.getLabId(), labName, e.getPurchaseDate(), e.getOriginalValue(),
                e.getStatus(), deviceLabel(e.getStatus()), e.getCreatedAt(), e.getUpdatedAt());
    }

    public List<EquipmentVO> toEquipmentVOs(List<Equipment> list) {
        Map<Long, String> labs = labNames(list.stream().map(Equipment::getLabId).collect(Collectors.toSet()));
        return list.stream().map(e -> toEquipmentVO(e, labs.get(e.getLabId()))).toList();
    }

    public List<BorrowVO> toBorrowVOs(List<BorrowRecord> list) {
        Map<Long, Equipment> equipments = equipmentMap(
                list.stream().map(BorrowRecord::getEquipmentId).collect(Collectors.toSet()));
        Set<Long> userIds = list.stream().map(BorrowRecord::getBorrowerId).collect(Collectors.toSet());
        userIds.addAll(list.stream().map(BorrowRecord::getApproverId).filter(Objects::nonNull).toList());
        Map<Long, String> users = userNames(userIds);
        Map<Long, String> labs = labNames(equipments.values().stream()
                .map(Equipment::getLabId).collect(Collectors.toSet()));
        LocalDateTime now = LocalDateTime.now();
        return list.stream().map(b -> {
            Equipment e = equipments.get(b.getEquipmentId());
            // 查询时动态标记逾期：DB 尚未被定时任务刷新的 BORROWED 超期记录也显示为 OVERDUE
            boolean overdue = BorrowStatus.OVERDUE.name().equals(b.getStatus())
                    || BorrowRules.isOverdue(b.getStatus(), b.getExpectedReturnAt(), now);
            String displayStatus = overdue && BorrowStatus.BORROWED.name().equals(b.getStatus())
                    ? BorrowStatus.OVERDUE.name() : b.getStatus();
            return new BorrowVO(b.getId(), b.getEquipmentId(),
                    e != null ? e.getCode() : null, e != null ? e.getName() : null,
                    e != null ? e.getLabId() : null, e != null ? labs.get(e.getLabId()) : null,
                    b.getBorrowerId(), users.get(b.getBorrowerId()),
                    b.getApproverId(), users.get(b.getApproverId()),
                    displayStatus, borrowLabel(displayStatus),
                    b.getApplyAt(), b.getExpectedReturnAt(), b.getRenewExpectedReturnAt(),
                    b.getPickupAt(), b.getReturnApplyAt(), b.getActualReturnAt(),
                    b.getRenewCount(), b.getPurpose(), b.getRejectReason(), overdue, b.getCreatedAt());
        }).toList();
    }

    public List<RepairVO> toRepairVOs(List<RepairRecord> list) {
        Map<Long, Equipment> equipments = equipmentMap(
                list.stream().map(RepairRecord::getEquipmentId).collect(Collectors.toSet()));
        Set<Long> userIds = list.stream().map(RepairRecord::getReporterId).collect(Collectors.toSet());
        userIds.addAll(list.stream().map(RepairRecord::getAssigneeId).filter(Objects::nonNull).toList());
        Map<Long, String> users = userNames(userIds);
        Map<Long, String> labs = labNames(equipments.values().stream()
                .map(Equipment::getLabId).collect(Collectors.toSet()));
        return list.stream().map(r -> {
            Equipment e = equipments.get(r.getEquipmentId());
            return new RepairVO(r.getId(), r.getEquipmentId(),
                    e != null ? e.getCode() : null, e != null ? e.getName() : null,
                    e != null ? e.getLabId() : null, e != null ? labs.get(e.getLabId()) : null,
                    r.getReporterId(), users.get(r.getReporterId()),
                    r.getAssigneeId(), users.get(r.getAssigneeId()),
                    r.getFaultDescription(), r.getStatus(), RepairStatus.labelOf(r.getStatus()),
                    r.getReportedAt(), r.getFinishedAt(), r.getResult(), r.getCreatedAt());
        }).toList();
    }

    public List<ConsumableVO> toConsumableVOs(List<Consumable> list) {
        Map<Long, String> labs = labNames(list.stream().map(Consumable::getLabId).collect(Collectors.toSet()));
        return list.stream().map(c -> new ConsumableVO(c.getId(), c.getName(), c.getSpec(), c.getUnit(),
                c.getLabId(), labs.get(c.getLabId()), c.getStock(), c.getWarningThreshold(),
                c.getStock() != null && c.getWarningThreshold() != null
                        && c.getStock() <= c.getWarningThreshold(),
                c.getCreatedAt(), c.getUpdatedAt())).toList();
    }

    public List<ConsumableFlowVO> toFlowVOs(List<ConsumableFlow> list) {
        Map<Long, String> users = userNames(
                list.stream().map(ConsumableFlow::getOperatorId).collect(Collectors.toSet()));
        Map<Long, String> consumables = new HashMap<>();
        List<Long> ids = distinctIds(list.stream().map(ConsumableFlow::getConsumableId).toList());
        if (!ids.isEmpty()) {
            for (Consumable c : consumableMapper.selectBatchIds(ids)) {
                consumables.put(c.getId(), c.getName());
            }
        }
        return list.stream().map(f -> new ConsumableFlowVO(f.getId(), f.getConsumableId(),
                consumables.get(f.getConsumableId()), f.getType(), f.getQuantity(),
                f.getOperatorId(), users.get(f.getOperatorId()), f.getRemark(), f.getCreatedAt())).toList();
    }

    public List<AnnouncementVO> toAnnouncementVOs(List<Announcement> list) {
        Map<Long, String> users = userNames(
                list.stream().map(Announcement::getPublisherId).collect(Collectors.toSet()));
        return list.stream().map(a -> new AnnouncementVO(a.getId(), a.getTitle(), a.getContent(),
                a.getPublisherId(), users.get(a.getPublisherId()), a.getPinned(),
                a.getCreatedAt(), a.getUpdatedAt())).toList();
    }

    public List<OperationLogVO> toLogVOs(List<OperationLog> list) {
        Map<Long, String> users = userNames(
                list.stream().map(OperationLog::getOperatorId).collect(Collectors.toSet()));
        return list.stream().map(l -> new OperationLogVO(l.getId(), l.getOperatorId(),
                users.get(l.getOperatorId()), l.getAction(), l.getTargetType(), l.getTargetId(),
                l.getDetail(), l.getIp(), l.getCreatedAt())).toList();
    }

    public static String deviceLabel(String status) {
        if (status == null) return null;
        try { return DeviceStatus.valueOf(status).getLabel(); }
        catch (IllegalArgumentException e) { return status; }
    }

    public static String borrowLabel(String status) {
        if (status == null) return null;
        try { return BorrowStatus.valueOf(status).getLabel(); }
        catch (IllegalArgumentException e) { return status; }
    }
}
