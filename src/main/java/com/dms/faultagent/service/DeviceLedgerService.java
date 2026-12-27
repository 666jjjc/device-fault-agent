package com.dms.faultagent.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.dms.faultagent.entity.Device;
import com.dms.faultagent.entity.DeviceCategory;
import com.dms.faultagent.entity.DeviceRepair;
import com.dms.faultagent.mapper.DeviceCategoryMapper;
import com.dms.faultagent.mapper.DeviceMapper;
import com.dms.faultagent.mapper.DeviceRepairMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 直接读取设备管理系统的 device / device_category / device_repair。
 */
@Service
public class DeviceLedgerService {

    public static final Map<Integer, String> STATUS_NAMES = Map.of(
            1, "在用", 2, "闲置", 3, "维修中", 4, "已报废");
    public static final Map<Integer, String> LOCATION_NAMES = Map.of(
            1, "机房", 2, "教室", 3, "宿舍");
    public static final Map<Integer, String> REPAIR_STATUS_NAMES = Map.of(
            0, "待处理", 1, "维修中", 2, "已完成");

    private final DeviceMapper deviceMapper;
    private final DeviceCategoryMapper categoryMapper;
    private final DeviceRepairMapper repairMapper;

    public DeviceLedgerService(DeviceMapper deviceMapper, DeviceCategoryMapper categoryMapper,
                               DeviceRepairMapper repairMapper) {
        this.deviceMapper = deviceMapper;
        this.categoryMapper = categoryMapper;
        this.repairMapper = repairMapper;
    }

    public Device findByCode(String deviceCode) {
        if (deviceCode == null || deviceCode.isBlank()) {
            return null;
        }
        Device device = deviceMapper.selectOne(Wrappers.<Device>lambdaQuery()
                .eq(Device::getDeviceCode, deviceCode.trim())
                .last("LIMIT 1"));
        enrich(device);
        return device;
    }

    public List<Device> search(String deviceCode, String deviceName, String keyword, int limit) {
        var wrapper = Wrappers.<Device>lambdaQuery();
        boolean hasCondition = false;
        if (deviceCode != null && !deviceCode.isBlank()) {
            wrapper.eq(Device::getDeviceCode, deviceCode.trim());
            hasCondition = true;
        }
        if (deviceName != null && !deviceName.isBlank()) {
            wrapper.like(Device::getDeviceName, deviceName.trim());
            hasCondition = true;
        }
        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim();
            wrapper.and(w -> w.like(Device::getDeviceCode, kw)
                    .or().like(Device::getDeviceName, kw)
                    .or().like(Device::getBrand, kw)
                    .or().like(Device::getModel, kw)
                    .or().like(Device::getRoomName, kw));
            hasCondition = true;
        }
        if (!hasCondition) {
            throw new IllegalArgumentException("lookup_device 需要 deviceCode、deviceName 或 keyword 之一");
        }
        wrapper.orderByAsc(Device::getId).last("LIMIT " + Math.max(1, Math.min(limit, 20)));
        List<Device> devices = deviceMapper.selectList(wrapper);
        for (Device device : devices) {
            enrich(device);
        }
        return devices;
    }

    public Device requireById(Long deviceId) {
        Device device = deviceMapper.selectById(deviceId);
        if (device == null) {
            throw new IllegalArgumentException("设备不存在: " + deviceId);
        }
        enrich(device);
        return device;
    }

    public List<DeviceRepair> repairHistory(Long deviceId, int limit) {
        List<DeviceRepair> repairs = repairMapper.selectList(Wrappers.<DeviceRepair>lambdaQuery()
                .eq(DeviceRepair::getDeviceId, deviceId)
                .orderByDesc(DeviceRepair::getCreateTime)
                .last("LIMIT " + Math.max(1, Math.min(limit, 20))));
        Device device = deviceMapper.selectById(deviceId);
        for (DeviceRepair repair : repairs) {
            if (device != null) {
                repair.setDeviceCode(device.getDeviceCode());
                repair.setDeviceName(device.getDeviceName());
            }
        }
        return repairs;
    }

    public long countRepairs() {
        return repairMapper.selectCount(Wrappers.lambdaQuery());
    }

    public DeviceCategory category(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        return categoryMapper.selectById(categoryId);
    }

    public String describe(Device device) {
        StringBuilder sb = new StringBuilder();
        sb.append("设备编号=").append(device.getDeviceCode())
                .append("，名称=").append(device.getDeviceName())
                .append("，分类=").append(nullToEmpty(device.getCategoryName()))
                .append("，品牌=").append(nullToEmpty(device.getBrand()))
                .append("，型号=").append(nullToEmpty(device.getModel()))
                .append("，场所=").append(LOCATION_NAMES.getOrDefault(device.getLocationType(), "未知"))
                .append(" ").append(nullToEmpty(device.getRoomName()))
                .append("，状态=").append(STATUS_NAMES.getOrDefault(device.getStatus(), "未知"));
        if (device.getRemark() != null && !device.getRemark().isBlank()) {
            sb.append("，备注=").append(device.getRemark());
        }
        return sb.toString();
    }

    public String describeRepairs(List<DeviceRepair> repairs) {
        if (repairs.isEmpty()) {
            return "该设备暂无历史维修工单。";
        }
        StringBuilder sb = new StringBuilder("历史维修工单 " + repairs.size() + " 条：");
        for (DeviceRepair repair : repairs) {
            sb.append("\n- 工单#").append(repair.getId())
                    .append(" 故障：").append(repair.getFaultDesc())
                    .append("；状态：").append(REPAIR_STATUS_NAMES.getOrDefault(repair.getRepairStatus(), "未知"));
            if (repair.getResult() != null && !repair.getResult().isBlank()) {
                sb.append("；结果：").append(repair.getResult());
            }
        }
        return sb.toString();
    }

    private void enrich(Device device) {
        if (device == null) {
            return;
        }
        DeviceCategory category = category(device.getCategoryId());
        device.setCategoryName(category == null ? "未分类" : category.getCategoryName());
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    public List<Device> listByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        List<Device> devices = new ArrayList<>();
        for (Long id : ids) {
            Device device = deviceMapper.selectById(id);
            if (device != null) {
                enrich(device);
                devices.add(device);
            }
        }
        return devices;
    }
}
