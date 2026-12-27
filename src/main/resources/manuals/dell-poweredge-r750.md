# 戴尔 PowerEdge R750 服务器维修手册
manual-id: dell-poweredge-r750
applies-to: 戴尔 PowerEdge R750 服务器

## [disk-fail] 硬盘告警或阵列降级
适用现象：前面板硬盘灯琥珀色，iDRAC 报告 Predictive Failure 或阵列 Degraded。
排查步骤：
1. 登录 iDRAC 记录故障盘槽位、序列号与虚拟磁盘状态。
2. 确认热备盘是否已自动重建。
3. 更换同规格硬盘后等待重建完成，期间避免再次拔盘。
4. 重建完成后导出硬件日志归档。

## [no-boot] 无法启动
适用现象：开机无显示或停在 POST。
排查步骤：
1. 查看 iDRAC 生命周期日志与前面板诊断灯。
2. 检查电源模块是否冗余在线。
3. 最小化内存配置后重新 POST。
