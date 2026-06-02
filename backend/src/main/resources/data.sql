INSERT INTO roles (code, name) VALUES
('ADMIN', '系统管理员'),
('ASSET_MANAGER', '资产管理员'),
('USER', '普通用户'),
('REPAIRER', '维修人员');

INSERT INTO users (username, password, real_name, phone, email, role_code, status) VALUES
('admin', 'b42fa87488ce18d22258962ba1bd7af072a372c1828583a07d05d4400909c840', '系统管理员', '13800000001', 'admin@campus.edu', 'ADMIN', 'ENABLED'),
('asset', 'bb04caf601112238ccb34ded81372fcf0c33e535089fb63b9132d432b4e76aa0', '资产管理员', '13800000002', 'asset@campus.edu', 'ASSET_MANAGER', 'ENABLED'),
('student', 'bb04caf601112238ccb34ded81372fcf0c33e535089fb63b9132d432b4e76aa0', '李同学', '13800000003', 'student@campus.edu', 'USER', 'ENABLED'),
('repair', 'bb04caf601112238ccb34ded81372fcf0c33e535089fb63b9132d432b4e76aa0', '维修老师', '13800000004', 'repair@campus.edu', 'REPAIRER', 'ENABLED');

INSERT INTO asset_categories (name, description) VALUES
('电子设备', '笔记本、平板、投影设备等'),
('实验器材', '实验室常用仪器与工具'),
('体育器材', '运动会与体育课器材'),
('摄影设备', '相机、镜头、稳定器等'),
('办公设备', '打印机、会议设备等'),
('教学设备', '课堂教学与活动设备');

INSERT INTO asset_locations (name, building, room, manager) VALUES
('信息楼 301', '信息楼', '301', '王老师'),
('实验室 A101', '实验楼A', '101', '赵老师'),
('学生活动中心', '学生活动中心', '器材室', '周老师'),
('图书馆设备室', '图书馆', 'B102', '陈老师'),
('体育馆器材室', '体育馆', '101', '刘老师');

INSERT INTO assets (asset_code, asset_name, category_id, brand_model, purchase_date, asset_value, location_id, manager_id, status, health_score, description, borrow_count, repair_count, qr_code) VALUES
('CA-EL-2024-001', 'ThinkPad 教学笔记本', 1, 'ThinkPad T14', '2024-03-12', 7200.00, 1, 2, 'AVAILABLE', 94, '移动教学与临时演示使用', 8, 1, 'QR-CA-EL-2024-001'),
('CA-TE-2023-002', '高清投影仪', 6, 'Epson CB-X49', '2023-09-01', 4600.00, 4, 2, 'BORROWED', 88, '大型课堂与社团活动投影', 15, 2, 'QR-CA-TE-2023-002'),
('CA-LA-2022-003', '数字示波器', 2, 'Rigol DS1054Z', '2022-05-20', 3200.00, 2, 2, 'REPAIRING', 62, '电子实验课程设备', 11, 4, 'QR-CA-LA-2022-003'),
('CA-SP-2025-004', '羽毛球拍套装', 3, 'Yonex Training Set', '2025-02-18', 980.00, 5, 2, 'AVAILABLE', 97, '体育课与学院活动借用', 21, 0, 'QR-CA-SP-2025-004'),
('CA-CA-2024-005', '活动摄影相机', 4, 'Canon R8', '2024-11-02', 12600.00, 3, 2, 'PENDING', 91, '校园活动摄影记录', 9, 1, 'QR-CA-CA-2024-005'),
('CA-OF-2021-006', '会议室打印机', 5, 'HP LaserJet Pro', '2021-04-16', 2800.00, 1, 2, 'SCRAPPED', 30, '老旧打印机，已进入报废流程', 4, 5, 'QR-CA-OF-2021-006'),
('CA-EL-2025-007', '移动平板套装', 1, 'iPad 10th Gen', '2025-08-12', 5600.00, 1, 2, 'AVAILABLE', 99, '课堂互动与签到活动使用', 3, 0, 'QR-CA-EL-2025-007');

INSERT INTO borrow_applications (asset_id, applicant_id, start_date, expected_return_date, reason, status, approver_id, approve_comment, approved_at) VALUES
(2, 3, '2026-05-01', '2026-05-08', '学院讲座需要投影设备', 'APPROVED', 2, '活动已备案，同意借用', CURRENT_TIMESTAMP),
(5, 3, '2026-05-10', '2026-05-12', '社团宣传片拍摄', 'PENDING', NULL, NULL, NULL);

INSERT INTO borrow_records (application_id, asset_id, borrower_id, borrow_date, expected_return_date, return_status) VALUES
(1, 2, 3, '2026-05-01', '2026-05-08', 'BORROWING');

INSERT INTO repair_orders (asset_id, reporter_id, repairer_id, source_type, problem_description, status, repair_result, repair_cost) VALUES
(3, 2, 4, 'MANUAL', '开机后通道一信号异常，需要检修探头接口', 'PROCESSING', '已完成初检，等待备件', 120.00);

INSERT INTO scrap_records (asset_id, applicant_id, approver_id, reason, status, result_comment, approved_at) VALUES
(6, 2, 1, '维修成本高于残值，建议报废', 'APPROVED', '同意报废并从可借用资产中移除', CURRENT_TIMESTAMP);

INSERT INTO asset_status_events (asset_id, operator_id, event_type, old_status, new_status, description) VALUES
(1, 2, 'CREATE', NULL, 'AVAILABLE', '资产入库'),
(2, 2, 'BORROW_APPROVE', 'PENDING', 'BORROWED', '学院讲座借用审批通过'),
(3, 2, 'REPAIR_CREATE', 'AVAILABLE', 'REPAIRING', '登记维修工单'),
(5, 3, 'BORROW_APPLY', 'AVAILABLE', 'PENDING', '社团宣传片拍摄申请'),
(6, 1, 'SCRAP_APPROVE', 'AVAILABLE', 'SCRAPPED', '报废审批通过');

INSERT INTO notifications (user_id, title, content, type, target_type, target_id) VALUES
(2, '有新的借用申请待审批', '活动摄影相机的借用申请正在等待审批。', 'APPROVAL', 'BORROW_APPLICATION', 2),
(3, '投影仪已逾期未还', '高清投影仪预计归还日期为 2026-05-08，请尽快归还。', 'OVERDUE', 'BORROW_RECORD', 1),
(4, '维修工单待处理', '数字示波器维修工单已分配给你。', 'REPAIR', 'REPAIR_ORDER', 1);

INSERT INTO inventory_tasks (title, location_id, status, creator_id, remark) VALUES
('期末设备盘点 - 信息楼', 1, 'OPEN', 2, '核对信息楼设备数量、状态与实际位置');

INSERT INTO inventory_items (task_id, asset_id, check_status, actual_location_id, description) VALUES
(1, 1, 'NORMAL', 1, '设备在位，状态正常'),
(1, 6, 'UNCHECKED', NULL, NULL),
(1, 7, 'UNCHECKED', NULL, NULL);

-- 扩展演示数据：更多用户、资产、借还、维修、报废、通知和盘点记录
INSERT INTO users (username, password, real_name, phone, email, role_code, status) VALUES
('student2', 'bb04caf601112238ccb34ded81372fcf0c33e535089fb63b9132d432b4e76aa0', '王同学', '13800000005', 'student2@campus.edu', 'USER', 'ENABLED'),
('student3', 'bb04caf601112238ccb34ded81372fcf0c33e535089fb63b9132d432b4e76aa0', '陈同学', '13800000006', 'student3@campus.edu', 'USER', 'ENABLED'),
('repair2', 'bb04caf601112238ccb34ded81372fcf0c33e535089fb63b9132d432b4e76aa0', '维修助教', '13800000007', 'repair2@campus.edu', 'REPAIRER', 'ENABLED'),
('asset2', 'bb04caf601112238ccb34ded81372fcf0c33e535089fb63b9132d432b4e76aa0', '设备管理员B', '13800000008', 'asset2@campus.edu', 'ASSET_MANAGER', 'ENABLED'),
('disabled', 'bb04caf601112238ccb34ded81372fcf0c33e535089fb63b9132d432b4e76aa0', '停用账号', '13800000009', 'disabled@campus.edu', 'USER', 'DISABLED');

INSERT INTO asset_categories (name, description) VALUES
('网络设备', '路由器、交换机、无线 AP 等'),
('创新实践设备', '创客空间、竞赛训练与创新实践设备');

INSERT INTO asset_locations (name, building, room, manager) VALUES
('创客空间 M201', '创新楼', 'M201', '黄老师'),
('体育馆二号仓', '体育馆', '202', '刘老师'),
('计算中心机房', '信息楼', 'B201', '吴老师');

INSERT INTO assets (asset_code, asset_name, category_id, brand_model, purchase_date, asset_value, location_id, manager_id, status, health_score, description, borrow_count, repair_count, qr_code) VALUES
('CA-EL-2024-008', 'MacBook Pro 课程演示机', 1, 'MacBook Pro 14', '2024-08-20', 14800.00, 1, 8, 'AVAILABLE', 96, '移动课程演示与竞赛培训', 12, 0, 'QR-CA-EL-2024-008'),
('CA-EL-2023-009', 'Dell 移动工作站', 1, 'Dell Precision 3581', '2023-06-15', 11800.00, 1, 2, 'BORROWED', 86, '数据分析课程临时借用', 18, 1, 'QR-CA-EL-2023-009'),
('CA-CA-2024-010', '索尼微单相机', 4, 'Sony A7M4', '2024-04-10', 16800.00, 3, 2, 'BORROWED', 90, '校园活动影像采集', 14, 1, 'QR-CA-CA-2024-010'),
('CA-CA-2022-011', '摄影三脚架套装', 4, 'Manfrotto Compact', '2022-10-05', 1200.00, 3, 2, 'AVAILABLE', 82, '摄影课程辅助器材', 33, 2, 'QR-CA-CA-2022-011'),
('CA-IN-2023-012', 'VR 头显套装', 8, 'Meta Quest 3', '2023-12-12', 4200.00, 6, 8, 'REPAIRING', 54, '虚拟仿真实验设备，手柄漂移维修中', 22, 5, 'QR-CA-IN-2023-012'),
('CA-LA-2024-013', '生物显微镜', 2, 'Olympus CX23', '2024-01-18', 8600.00, 2, 2, 'AVAILABLE', 93, '生物实验教学设备', 6, 0, 'QR-CA-LA-2024-013'),
('CA-LA-2022-014', '数字万用表套装', 2, 'Fluke 17B+', '2022-09-09', 2200.00, 2, 2, 'AVAILABLE', 79, '电工实验分组设备', 27, 2, 'QR-CA-LA-2022-014'),
('CA-IN-2025-015', '航拍无人机', 8, 'DJI Air 3', '2025-03-05', 6980.00, 6, 8, 'PENDING', 98, '创新实践航拍训练', 4, 0, 'QR-CA-IN-2025-015'),
('CA-OF-2024-016', '移动音响', 5, 'JBL PartyBox', '2024-05-21', 2600.00, 3, 2, 'AVAILABLE', 95, '社团活动扩声设备', 16, 0, 'QR-CA-OF-2024-016'),
('CA-IN-2021-017', '3D 打印机', 8, 'Bambu Lab X1', '2021-11-11', 9800.00, 6, 8, 'REPAIRING', 48, '喷头堵塞，等待维修确认', 40, 7, 'QR-CA-IN-2021-017'),
('CA-NW-2024-018', '无线 AP 套装', 7, 'H3C WA6320', '2024-07-01', 3600.00, 8, 8, 'AVAILABLE', 92, '临时活动网络覆盖', 10, 1, 'QR-CA-NW-2024-018'),
('CA-SP-2020-019', '篮球训练套装', 3, 'Molten Training', '2020-09-01', 1500.00, 7, 2, 'LOST', 0, '盘点缺失，待责任认定', 52, 3, 'QR-CA-SP-2020-019'),
('CA-TE-2019-020', '旧款投影仪', 6, 'BenQ MX560', '2019-03-01', 3200.00, 4, 2, 'SCRAPPED', 0, '亮度衰减严重，已报废', 35, 8, 'QR-CA-TE-2019-020'),
('CA-EL-2025-021', '会议平板', 1, 'MAXHUB V6', '2025-01-16', 18000.00, 1, 8, 'AVAILABLE', 99, '会议协同与远程答辩使用', 2, 0, 'QR-CA-EL-2025-021'),
('CA-TE-2023-022', '激光翻页笔套装', 6, 'Logitech R500', '2023-02-10', 600.00, 4, 2, 'AVAILABLE', 88, '教学演示辅助设备', 45, 1, 'QR-CA-TE-2023-022'),
('CA-CA-2025-023', '运动相机', 4, 'GoPro Hero 12', '2025-04-08', 3200.00, 3, 2, 'AVAILABLE', 99, '体育活动记录', 5, 0, 'QR-CA-CA-2025-023'),
('CA-LA-2023-024', '直流稳压电源', 2, 'ITECH IT6720', '2023-08-08', 2600.00, 2, 2, 'BORROWED', 82, '电子实验课程借用中', 19, 2, 'QR-CA-LA-2023-024'),
('CA-TE-2024-025', '智能白板摄像头', 6, 'OBSBOT Tiny 2', '2024-09-09', 2100.00, 4, 8, 'AVAILABLE', 97, '智慧教室录课使用', 7, 0, 'QR-CA-TE-2024-025');

INSERT INTO borrow_applications (asset_id, applicant_id, start_date, expected_return_date, reason, status, approver_id, approve_comment, approved_at) VALUES
(9, 5, '2026-05-20', '2026-05-30', '数据分析课程项目展示', 'APPROVED', 2, '课程备案完整，同意借用', CURRENT_TIMESTAMP),
(10, 6, '2026-05-23', '2026-05-29', '学院宣传片补拍', 'APPROVED', 8, '注意按时归还电池和存储卡', CURRENT_TIMESTAMP),
(15, 5, '2026-06-01', '2026-06-04', '创新实践航拍训练', 'PENDING', NULL, NULL, NULL),
(11, 6, '2026-05-18', '2026-05-19', '摄影课程作业', 'REJECTED', 2, '该时段已有课程预约', CURRENT_TIMESTAMP),
(14, 5, '2026-05-22', '2026-05-23', '社团维修工具借用', 'CANCELLED', 5, '申请人取消', CURRENT_TIMESTAMP),
(24, 3, '2026-05-15', '2026-05-25', '电子实验课程补测', 'APPROVED', 2, '同意借用，请注意实验安全', CURRENT_TIMESTAMP),
(23, 5, '2026-05-02', '2026-05-04', '运动会记录', 'APPROVED', 8, '同意借用', CURRENT_TIMESTAMP);

INSERT INTO borrow_records (application_id, asset_id, borrower_id, borrow_date, expected_return_date, actual_return_date, return_requested_at, return_status, overdue_days, check_result, damage_description) VALUES
(3, 9, 5, '2026-05-20', '2026-05-30', NULL, NULL, 'BORROWING', 0, NULL, NULL),
(4, 10, 6, '2026-05-23', '2026-05-29', NULL, CURRENT_TIMESTAMP, 'RETURN_REQUESTED', 0, NULL, NULL),
(8, 24, 3, '2026-05-15', '2026-05-25', NULL, NULL, 'BORROWING', 0, NULL, NULL),
(9, 23, 5, '2026-05-02', '2026-05-04', '2026-05-04', NULL, 'RETURNED', 0, 'GOOD', NULL);

INSERT INTO repair_orders (asset_id, reporter_id, repairer_id, source_type, problem_description, status, repair_result, repair_cost, completed_at) VALUES
(12, 8, 7, 'MANUAL', 'VR 手柄漂移，定位不稳定', 'PENDING', NULL, 0.00, NULL),
(17, 8, 4, 'MANUAL', '3D 打印机喷头堵塞，平台校准失败', 'PROCESSING', '已拆机清理，等待测试打印', 260.00, NULL),
(1, 2, 4, 'MANUAL', '系统镜像损坏，重装教学环境', 'COMPLETED', '已重装系统并恢复软件环境', 80.00, CURRENT_TIMESTAMP),
(20, 2, 7, 'MANUAL', '灯泡亮度不足且主板老化', 'UNREPAIRABLE', '维修成本过高，建议报废', 500.00, CURRENT_TIMESTAMP);

INSERT INTO scrap_records (asset_id, applicant_id, approver_id, reason, status, result_comment, approved_at) VALUES
(20, 2, 1, '亮度衰减严重且主板老化，维修成本过高', 'APPROVED', '同意报废并移出可借资产', CURRENT_TIMESTAMP),
(17, 8, NULL, '连续维修次数过多，申请评估报废', 'PENDING', NULL, NULL),
(12, 8, 1, '手柄故障但仍可维修，暂不报废', 'REJECTED', '先完成维修流程，再根据结果判断', CURRENT_TIMESTAMP);

INSERT INTO operation_logs (operator_id, module, action, target_id, detail) VALUES
(8, '资产管理', '新增资产', 15, '航拍无人机'),
(2, '借用审批', '审批通过', 3, 'Dell 移动工作站'),
(8, '借用审批', '审批通过', 4, '索尼微单相机'),
(5, '归还申请', '申请归还', 3, '索尼微单相机'),
(4, '维修工单', '更新状态', 3, 'PROCESSING'),
(1, '报废管理', '审批通过', 2, '旧款投影仪'),
(8, '资产盘点', '创建盘点任务', 2, '实验室设备专项盘点');

INSERT INTO asset_status_events (asset_id, operator_id, event_type, old_status, new_status, description) VALUES
(8, 8, 'CREATE', NULL, 'AVAILABLE', '资产入库：MacBook Pro 课程演示机'),
(9, 5, 'BORROW_APPLY', 'AVAILABLE', 'PENDING', '提交借用申请：数据分析课程项目展示'),
(9, 2, 'BORROW_APPROVE', 'PENDING', 'BORROWED', '审批通过：课程备案完整'),
(10, 6, 'BORROW_APPLY', 'AVAILABLE', 'PENDING', '提交借用申请：学院宣传片补拍'),
(10, 8, 'BORROW_APPROVE', 'PENDING', 'BORROWED', '审批通过：注意附件清点'),
(10, 6, 'RETURN_REQUEST', 'BORROWED', 'BORROWED', '借用人已申请归还，待验收'),
(12, 8, 'REPAIR_CREATE', 'AVAILABLE', 'REPAIRING', '创建维修工单：VR 手柄漂移'),
(15, 5, 'BORROW_APPLY', 'AVAILABLE', 'PENDING', '创新实践航拍训练申请'),
(17, 8, 'REPAIR_CREATE', 'AVAILABLE', 'REPAIRING', '创建维修工单：3D 打印机喷头堵塞'),
(19, 2, 'INVENTORY_MISSING', 'AVAILABLE', 'LOST', '盘点发现篮球训练套装缺失'),
(20, 1, 'SCRAP_APPROVE', 'REPAIRING', 'SCRAPPED', '旧款投影仪报废审批通过'),
(23, 8, 'RETURN_GOOD', 'BORROWED', 'AVAILABLE', '运动相机归还验收完好'),
(24, 2, 'BORROW_APPROVE', 'PENDING', 'BORROWED', '电子实验课程补测审批通过');

INSERT INTO notifications (user_id, title, content, type, target_type, target_id) VALUES
(2, '航拍无人机待审批', '航拍无人机的借用申请等待审批。', 'APPROVAL', 'BORROW_APPLICATION', 5),
(5, '借用申请已通过', 'Dell 移动工作站借用申请已通过。', 'APPROVAL', 'BORROW_APPLICATION', 3),
(6, '归还申请已提交', '索尼微单相机已申请归还，请等待管理员验收。', 'RETURN', 'BORROW_RECORD', 3),
(2, '有资产待归还验收', '索尼微单相机已申请归还。', 'RETURN', 'BORROW_RECORD', 3),
(3, '直流稳压电源即将逾期', '直流稳压电源预计归还日期为 2026-05-25，请及时处理。', 'OVERDUE', 'BORROW_RECORD', 4),
(7, '新的维修工单', 'VR 头显套装维修工单已分配给你。', 'REPAIR', 'REPAIR_ORDER', 2),
(4, '维修工单处理中', '3D 打印机维修工单正在处理中。', 'REPAIR', 'REPAIR_ORDER', 3),
(8, '报废申请待审批', '3D 打印机提交了报废评估申请。', 'SCRAP', 'SCRAP_RECORD', 3);

INSERT INTO inventory_tasks (title, location_id, status, creator_id, remark, completed_at) VALUES
('实验室设备专项盘点', 2, 'COMPLETED', 8, '检查实验室 A101 实验器材状态', CURRENT_TIMESTAMP),
('全校高价值设备抽盘', NULL, 'OPEN', 1, '抽查价值较高且借用频繁的设备', NULL);

INSERT INTO inventory_items (task_id, asset_id, check_status, actual_location_id, description, checked_by, checked_at) VALUES
(2, 3, 'DAMAGED', 2, '示波器通道异常，已转维修', 8, CURRENT_TIMESTAMP),
(2, 13, 'NORMAL', 2, '显微镜在位且状态正常', 8, CURRENT_TIMESTAMP),
(2, 14, 'NORMAL', 2, '万用表套装数量齐全', 8, CURRENT_TIMESTAMP),
(2, 24, 'NORMAL', 2, '设备已借出，有借用记录可追踪', 8, CURRENT_TIMESTAMP),
(3, 8, 'UNCHECKED', NULL, NULL, NULL, NULL),
(3, 10, 'UNCHECKED', NULL, NULL, NULL, NULL),
(3, 17, 'UNCHECKED', NULL, NULL, NULL, NULL),
(3, 21, 'UNCHECKED', NULL, NULL, NULL, NULL);
