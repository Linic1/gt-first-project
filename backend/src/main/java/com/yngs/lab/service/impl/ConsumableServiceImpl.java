package com.yngs.lab.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yngs.lab.common.BusinessException;
import com.yngs.lab.common.PageHelper;
import com.yngs.lab.dto.ConsumableRequest;
import com.yngs.lab.dto.StockChangeRequest;
import com.yngs.lab.entity.Consumable;
import com.yngs.lab.entity.ConsumableFlow;
import com.yngs.lab.entity.Laboratory;
import com.yngs.lab.mapper.ConsumableFlowMapper;
import com.yngs.lab.mapper.ConsumableMapper;
import com.yngs.lab.mapper.LaboratoryMapper;
import com.yngs.lab.security.CurrentUser;
import com.yngs.lab.service.ConsumableService;
import com.yngs.lab.service.OperationLogService;
import com.yngs.lab.service.PermissionHelper;
import com.yngs.lab.service.VoSupport;
import com.yngs.lab.vo.ConsumableFlowVO;
import com.yngs.lab.vo.ConsumableVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** 耗材实现：出入库以条件更新改库存（防超卖）并在同一事务写流水。 */
@Service
public class ConsumableServiceImpl implements ConsumableService {

    private final ConsumableMapper consumableMapper;
    private final ConsumableFlowMapper consumableFlowMapper;
    private final LaboratoryMapper laboratoryMapper;
    private final PermissionHelper permissionHelper;
    private final OperationLogService operationLogService;
    private final VoSupport voSupport;

    public ConsumableServiceImpl(ConsumableMapper consumableMapper, ConsumableFlowMapper consumableFlowMapper,
                                 LaboratoryMapper laboratoryMapper, PermissionHelper permissionHelper,
                                 OperationLogService operationLogService, VoSupport voSupport) {
        this.consumableMapper = consumableMapper;
        this.consumableFlowMapper = consumableFlowMapper;
        this.laboratoryMapper = laboratoryMapper;
        this.permissionHelper = permissionHelper;
        this.operationLogService = operationLogService;
        this.voSupport = voSupport;
    }

    @Override
    public IPage<ConsumableVO> page(long page, long size, String keyword, Long labId) {
        CurrentUser user = permissionHelper.current();
        permissionHelper.requireAdmin();
        LambdaQueryWrapper<Consumable> wrapper = new LambdaQueryWrapper<>();
        if (user.isLabAdmin()) {
            List<Long> myLabs = permissionHelper.myLabIds();
            if (myLabs.isEmpty()) return PageHelper.empty(page, size);
            wrapper.in(Consumable::getLabId, myLabs);
        }
        wrapper.eq(labId != null, Consumable::getLabId, labId)
                .like(keyword != null && !keyword.isBlank(), Consumable::getName,
                        keyword != null ? keyword.trim() : null)
                .orderByAsc(Consumable::getLabId)
                .orderByAsc(Consumable::getId);
        Page<Consumable> result = consumableMapper.selectPage(PageHelper.of(page, size), wrapper);
        return PageHelper.convert(result, voSupport.toConsumableVOs(result.getRecords()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ConsumableVO create(ConsumableRequest request) {
        CurrentUser user = permissionHelper.current();
        permissionHelper.requireAdmin();
        requireLab(request.labId());
        permissionHelper.assertManageLab(request.labId());
        Consumable consumable = new Consumable();
        consumable.setName(request.name().trim());
        consumable.setSpec(request.spec());
        consumable.setUnit(request.unit());
        consumable.setLabId(request.labId());
        consumable.setStock(request.stock() != null ? request.stock() : 0);
        consumable.setWarningThreshold(request.warningThreshold() != null ? request.warningThreshold() : 0);
        consumableMapper.insert(consumable);
        if (consumable.getStock() > 0) {
            insertFlow(consumable.getId(), "IN", consumable.getStock(), user.id(), "初始库存");
        }
        operationLogService.log("CONSUMABLE_CREATE", "consumable", consumable.getId(),
                "新增耗材 " + consumable.getName() + "，初始库存 " + consumable.getStock());
        return toVO(consumable);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ConsumableVO update(Long id, ConsumableRequest request) {
        permissionHelper.requireAdmin();
        Consumable consumable = requireConsumable(id);
        permissionHelper.assertManageLab(consumable.getLabId());
        requireLab(request.labId());
        permissionHelper.assertManageLab(request.labId());
        consumable.setName(request.name().trim());
        consumable.setSpec(request.spec());
        consumable.setUnit(request.unit());
        consumable.setLabId(request.labId());
        if (request.warningThreshold() != null) {
            consumable.setWarningThreshold(request.warningThreshold());
        }
        // 注意：编辑不改库存，库存只能走入库/出库接口以保证流水完整
        consumableMapper.updateById(consumable);
        operationLogService.log("CONSUMABLE_UPDATE", "consumable", id,
                "编辑耗材 " + consumable.getName());
        return toVO(requireConsumable(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        permissionHelper.requireAdmin();
        Consumable consumable = requireConsumable(id);
        permissionHelper.assertManageLab(consumable.getLabId());
        consumableMapper.deleteById(id); // 逻辑删除，流水保留
        operationLogService.log("CONSUMABLE_DELETE", "consumable", id,
                "删除耗材 " + consumable.getName());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ConsumableVO stockIn(Long id, StockChangeRequest request) {
        CurrentUser user = permissionHelper.current();
        permissionHelper.requireAdmin();
        Consumable consumable = requireConsumable(id);
        permissionHelper.assertManageLab(consumable.getLabId());
        int rows = consumableMapper.update(null, new LambdaUpdateWrapper<Consumable>()
                .eq(Consumable::getId, id)
                .setSql("stock = stock + {0}, version = version + 1", request.quantity()));
        if (rows == 0) {
            throw BusinessException.conflict("耗材状态已变更，入库失败");
        }
        insertFlow(id, "IN", request.quantity(), user.id(), request.remark());
        operationLogService.log("CONSUMABLE_IN", "consumable", id,
                "耗材 " + consumable.getName() + " 入库 " + request.quantity()
                        + (request.remark() != null && !request.remark().isBlank()
                        ? "，备注：" + request.remark().trim() : ""));
        return toVO(requireConsumable(id));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ConsumableVO stockOut(Long id, StockChangeRequest request) {
        CurrentUser user = permissionHelper.current();
        permissionHelper.requireAdmin();
        Consumable consumable = requireConsumable(id);
        permissionHelper.assertManageLab(consumable.getLabId());
        // 条件更新：库存充足才扣减，并发下不会超卖
        int rows = consumableMapper.update(null, new LambdaUpdateWrapper<Consumable>()
                .eq(Consumable::getId, id)
                .ge(Consumable::getStock, request.quantity())
                .setSql("stock = stock - {0}, version = version + 1", request.quantity()));
        if (rows == 0) {
            throw BusinessException.conflict("库存不足，当前库存 "
                    + (consumable.getStock() != null ? consumable.getStock() : 0));
        }
        insertFlow(id, "OUT", request.quantity(), user.id(), request.remark());
        operationLogService.log("CONSUMABLE_OUT", "consumable", id,
                "耗材 " + consumable.getName() + " 出库 " + request.quantity()
                        + (request.remark() != null && !request.remark().isBlank()
                        ? "，备注：" + request.remark().trim() : ""));
        return toVO(requireConsumable(id));
    }

    @Override
    public IPage<ConsumableFlowVO> flows(long page, long size, Long consumableId, String type) {
        CurrentUser user = permissionHelper.current();
        permissionHelper.requireAdmin();
        LambdaQueryWrapper<ConsumableFlow> wrapper = new LambdaQueryWrapper<>();
        if (user.isLabAdmin()) {
            List<Long> myLabs = permissionHelper.myLabIds();
            if (myLabs.isEmpty()) return PageHelper.empty(page, size);
            List<Long> consumableIds = consumableMapper.selectList(new LambdaQueryWrapper<Consumable>()
                            .in(Consumable::getLabId, myLabs).select(Consumable::getId))
                    .stream().map(Consumable::getId).toList();
            if (consumableIds.isEmpty()) return PageHelper.empty(page, size);
            wrapper.in(ConsumableFlow::getConsumableId, consumableIds);
        }
        wrapper.eq(consumableId != null, ConsumableFlow::getConsumableId, consumableId)
                .eq(type != null && !type.isBlank(), ConsumableFlow::getType,
                        type != null ? type.trim() : null)
                .orderByDesc(ConsumableFlow::getCreatedAt)
                .orderByDesc(ConsumableFlow::getId);
        Page<ConsumableFlow> result = consumableFlowMapper.selectPage(PageHelper.of(page, size), wrapper);
        return PageHelper.convert(result, voSupport.toFlowVOs(result.getRecords()));
    }

    @Override
    public List<ConsumableVO> warnings() {
        CurrentUser user = permissionHelper.current();
        permissionHelper.requireAdmin();
        LambdaQueryWrapper<Consumable> wrapper = new LambdaQueryWrapper<Consumable>()
                .apply("stock <= warning_threshold"); // 固定 SQL 片段，无外部输入，无注入风险
        if (user.isLabAdmin()) {
            List<Long> myLabs = permissionHelper.myLabIds();
            if (myLabs.isEmpty()) return List.of();
            wrapper.in(Consumable::getLabId, myLabs);
        }
        wrapper.orderByAsc(Consumable::getStock).orderByAsc(Consumable::getId);
        return voSupport.toConsumableVOs(consumableMapper.selectList(wrapper));
    }

    private void insertFlow(Long consumableId, String type, int quantity, Long operatorId, String remark) {
        ConsumableFlow flow = new ConsumableFlow();
        flow.setConsumableId(consumableId);
        flow.setType(type);
        flow.setQuantity(quantity);
        flow.setOperatorId(operatorId);
        flow.setRemark(remark);
        consumableFlowMapper.insert(flow);
    }

    private Consumable requireConsumable(Long id) {
        Consumable consumable = consumableMapper.selectById(id);
        if (consumable == null) throw BusinessException.notFound("耗材不存在");
        return consumable;
    }

    private void requireLab(Long labId) {
        Laboratory lab = laboratoryMapper.selectById(labId);
        if (lab == null) throw BusinessException.badRequest("所属实验室不存在");
    }

    private ConsumableVO toVO(Consumable consumable) {
        return voSupport.toConsumableVOs(List.of(consumable)).get(0);
    }
}
