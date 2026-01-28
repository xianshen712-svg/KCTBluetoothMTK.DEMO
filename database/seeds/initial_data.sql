-- 初始种子数据
-- 插入测试用户
INSERT INTO users (username, email, phone_number, emergency_contact) VALUES
('test_user_1', 'test1@example.com', '+1234567890', 'Emergency Contact 1'),
('test_user_2', 'test2@example.com', '+0987654321', 'Emergency Contact 2');

-- 插入测试设备
INSERT INTO devices (device_id, device_name, user_id, last_connected) VALUES
('ABC123DEF456', 'SmartWatch Model X1', 1, NOW()),
('XYZ789UVW012', 'SmartBand Pro', 2, NOW());

-- 插入测试SOS事件
INSERT INTO sos_events (device_id, user_id, event_type, additional_text, location_lat, location_lng, status) VALUES
(1, 1, 'sos_call', 'Help needed at home address', 39.904211, 116.407395, 'pending'),
(2, 2, 'ect_request', 'Emergency call requested', 22.396428, 114.109497, 'processed');