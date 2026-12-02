-- TruckWeb SQL Server schema. Executed only for a newly created or empty database.

CREATE TABLE app_users (
    id UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    full_name NVARCHAR(200) NOT NULL,
    email NVARCHAR(320) NULL,
    role VARCHAR(30) NOT NULL,
    enabled BIT NOT NULL CONSTRAINT df_app_users_enabled DEFAULT 1,
    online BIT NOT NULL CONSTRAINT df_app_users_online DEFAULT 1,
    base_salary DECIMAL(14, 2) NOT NULL CONSTRAINT df_app_users_base_salary DEFAULT 0,
    CONSTRAINT ck_app_users_role CHECK (role IN ('ADMIN', 'ACCOUNTANT', 'MANAGER', 'DRIVER'))
);
CREATE UNIQUE INDEX ux_app_users_email ON app_users(email) WHERE email IS NOT NULL;

CREATE TABLE user_setting (
    id UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    user_id UNIQUEIDENTIFIER NOT NULL,
    setting_key VARCHAR(100) NOT NULL,
    setting_value NVARCHAR(2000) NOT NULL,
    CONSTRAINT uq_user_setting_user_key UNIQUE (user_id, setting_key),
    CONSTRAINT fk_user_setting_user FOREIGN KEY (user_id) REFERENCES app_users(id)
);

CREATE TABLE truck (
    id UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    license_plate VARCHAR(30) NOT NULL UNIQUE,
    capacity DECIMAL(12, 2) NOT NULL,
    status VARCHAR(30) NOT NULL CONSTRAINT df_truck_status DEFAULT 'AVAILABLE',
    driver_id UNIQUEIDENTIFIER NULL,
    CONSTRAINT ck_truck_status CHECK (status IN ('AVAILABLE', 'IN_USE', 'UNDER_MAINTENANCE')),
    CONSTRAINT fk_truck_driver FOREIGN KEY (driver_id) REFERENCES app_users(id)
);

CREATE TABLE locations (
    id UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    location_name NVARCHAR(150) NOT NULL UNIQUE,
    province NVARCHAR(100) NOT NULL,
    status VARCHAR(20) NOT NULL CONSTRAINT df_locations_status DEFAULT 'ACTIVE',
    address NVARCHAR(500) NOT NULL,
    location_type VARCHAR(20) NOT NULL,
    CONSTRAINT ck_locations_status CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_locations_type CHECK (location_type IN ('SUPPLIER', 'WAREHOUSE', 'CUSTOMER', 'OTHER'))
);

CREATE TABLE inventory_good (
    id UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    name NVARCHAR(200) NOT NULL UNIQUE,
    good_code NVARCHAR(100) NOT NULL CONSTRAINT uq_inventory_good_good_code UNIQUE,
    description NVARCHAR(1000) NULL
);

CREATE TABLE route_template (
    id UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    name NVARCHAR(200) NOT NULL,
    origin_location_id UNIQUEIDENTIFIER NOT NULL,
    destination_location_id UNIQUEIDENTIFIER NOT NULL,
    active BIT NOT NULL CONSTRAINT df_route_template_active DEFAULT 1,
    CONSTRAINT fk_route_template_origin_location FOREIGN KEY (origin_location_id) REFERENCES locations(id),
    CONSTRAINT fk_route_template_destination_location FOREIGN KEY (destination_location_id) REFERENCES locations(id)
);

CREATE TABLE transport_schedules (
    id UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    route_id UNIQUEIDENTIFIER NULL,
    truck_id UNIQUEIDENTIFIER NOT NULL,
    driver_id UNIQUEIDENTIFIER NOT NULL,
    scheduled_at DATETIME2 NOT NULL,
    start_at DATETIME2 NULL,
    end_at DATETIME2 NULL,
    schedule_salary DECIMAL(14, 2) NOT NULL CONSTRAINT df_schedule_salary DEFAULT 0,
    document_urls NVARCHAR(2000) NULL,
    status VARCHAR(30) NOT NULL CONSTRAINT df_schedule_status DEFAULT 'DRAFT',
    submitted_at DATETIME2 NULL,
    approved_at DATETIME2 NULL,
    CONSTRAINT ck_schedule_status CHECK (status IN ('DRAFT', 'PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT fk_schedule_route FOREIGN KEY (route_id) REFERENCES route_template(id),
    CONSTRAINT fk_schedule_truck FOREIGN KEY (truck_id) REFERENCES truck(id),
    CONSTRAINT fk_schedule_driver FOREIGN KEY (driver_id) REFERENCES app_users(id)
);

CREATE TABLE schedule_expense_type (
    id UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    name NVARCHAR(100) NOT NULL UNIQUE,
    active BIT NOT NULL CONSTRAINT df_schedule_expense_type_active DEFAULT 1
);

CREATE TABLE expense (
    id UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    truck_id UNIQUEIDENTIFIER NOT NULL,
    schedule_id UNIQUEIDENTIFIER NULL,
    requester_id UNIQUEIDENTIFIER NOT NULL,
    amount DECIMAL(14, 2) NOT NULL,
    type_id UNIQUEIDENTIFIER NOT NULL,
    description NVARCHAR(2000) NULL,
    status VARCHAR(30) NOT NULL CONSTRAINT df_expense_status DEFAULT 'DRAFT',
    submitted_at DATETIME2 NULL,
    approved_at DATETIME2 NULL,
    CONSTRAINT ck_expense_status CHECK (status IN ('DRAFT', 'PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT fk_expense_truck FOREIGN KEY (truck_id) REFERENCES truck(id),
    CONSTRAINT fk_expense_schedule FOREIGN KEY (schedule_id) REFERENCES transport_schedules(id),
    CONSTRAINT fk_expense_requester FOREIGN KEY (requester_id) REFERENCES app_users(id),
    CONSTRAINT fk_expense_type FOREIGN KEY (type_id) REFERENCES schedule_expense_type(id)
);

CREATE TABLE inventory_transaction_legacy (
    id UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    direction VARCHAR(20) NOT NULL,
    goods_id UNIQUEIDENTIFIER NOT NULL,
    quantity DECIMAL(14, 2) NOT NULL,
    origin_location_id UNIQUEIDENTIFIER NULL,
    destination_location_id UNIQUEIDENTIFIER NULL,
    occurred_at DATETIME2 NOT NULL,
    responsible_id UNIQUEIDENTIFIER NOT NULL,
    schedule_id UNIQUEIDENTIFIER NULL,
    CONSTRAINT ck_inventory_direction CHECK (direction IN ('INBOUND', 'OUTBOUND', 'TRANSFER')),
    CONSTRAINT fk_inventory_legacy_goods FOREIGN KEY (goods_id) REFERENCES inventory_good(id),
    CONSTRAINT fk_inventory_legacy_origin_location FOREIGN KEY (origin_location_id) REFERENCES locations(id),
    CONSTRAINT fk_inventory_legacy_destination_location FOREIGN KEY (destination_location_id) REFERENCES locations(id),
    CONSTRAINT fk_inventory_legacy_responsible FOREIGN KEY (responsible_id) REFERENCES app_users(id),
    CONSTRAINT fk_inventory_legacy_schedule FOREIGN KEY (schedule_id) REFERENCES transport_schedules(id)
);

CREATE TABLE transport_order (
    id UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    goods_id UNIQUEIDENTIFIER NOT NULL,
    quantity DECIMAL(14, 2) NOT NULL,
    origin_location_id UNIQUEIDENTIFIER NOT NULL,
    destination_location_id UNIQUEIDENTIFIER NOT NULL,
    direction VARCHAR(20) NOT NULL,
    CONSTRAINT ck_transport_order_direction CHECK (direction IN ('INBOUND', 'OUTBOUND', 'TRANSFER', 'DELIVERY')),
    CONSTRAINT fk_transport_order_goods FOREIGN KEY (goods_id) REFERENCES inventory_good(id),
    CONSTRAINT fk_transport_order_origin FOREIGN KEY (origin_location_id) REFERENCES locations(id),
    CONSTRAINT fk_transport_order_destination FOREIGN KEY (destination_location_id) REFERENCES locations(id)
);

CREATE TABLE schedule_goods (
    id UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    schedule_id UNIQUEIDENTIFIER NOT NULL,
    transport_order_id UNIQUEIDENTIFIER NOT NULL,
    create_at DATETIME2 NOT NULL CONSTRAINT df_schedule_goods_create_at DEFAULT SYSUTCDATETIME(),
    status VARCHAR(20) NOT NULL CONSTRAINT df_schedule_goods_status DEFAULT 'ON_SHIPPING',
    CONSTRAINT ck_schedule_goods_status CHECK (status IN ('COMPLETE', 'ON_SHIPPING')),
    CONSTRAINT uq_schedule_goods_order UNIQUE (transport_order_id),
    CONSTRAINT fk_schedule_goods_schedule FOREIGN KEY (schedule_id) REFERENCES transport_schedules(id),
    CONSTRAINT fk_schedule_goods_order FOREIGN KEY (transport_order_id) REFERENCES transport_order(id)
);

CREATE TABLE inventory_transaction (
    id UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    transport_order_id UNIQUEIDENTIFIER NOT NULL,
    transaction_type VARCHAR(20) NOT NULL,
    origin_location_id UNIQUEIDENTIFIER NULL,
    destination_location_id UNIQUEIDENTIFIER NULL,
    create_at DATETIME2 NOT NULL CONSTRAINT df_inventory_transaction_create_at DEFAULT SYSUTCDATETIME(),
    CONSTRAINT ck_inventory_transaction_type CHECK (transaction_type IN ('RECEIPT', 'ISSUE', 'TRANSFER', 'LOAD', 'UNLOAD', 'DELIVERY')),
    CONSTRAINT fk_inventory_transaction_order FOREIGN KEY (transport_order_id) REFERENCES transport_order(id),
    CONSTRAINT fk_inventory_transaction_origin FOREIGN KEY (origin_location_id) REFERENCES locations(id),
    CONSTRAINT fk_inventory_transaction_destination FOREIGN KEY (destination_location_id) REFERENCES locations(id)
);

CREATE TABLE payroll_advance (
    id UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    user_id UNIQUEIDENTIFIER NOT NULL,
    amount DECIMAL(14, 2) NOT NULL,
    advance_date DATE NOT NULL,
    note NVARCHAR(1000) NULL,
    status VARCHAR(20) NOT NULL CONSTRAINT df_payroll_advance_status DEFAULT 'APPROVED',
    submitted_at DATETIME2 NULL,
    approved_at DATETIME2 NULL,
    CONSTRAINT ck_payroll_advance_status CHECK (status IN ('DRAFT', 'PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT fk_payroll_advance_user FOREIGN KEY (user_id) REFERENCES app_users(id)
);

CREATE INDEX ix_truck_driver ON truck(driver_id);
CREATE INDEX ix_schedule_truck_date ON transport_schedules(truck_id, scheduled_at);
CREATE INDEX ix_expense_truck ON expense(truck_id);
CREATE INDEX ix_expense_schedule ON expense(schedule_id);
CREATE INDEX ix_inventory_legacy_goods_id ON inventory_transaction_legacy(goods_id);
CREATE INDEX ix_inventory_legacy_schedule_id ON inventory_transaction_legacy(schedule_id);
CREATE INDEX ix_transport_order_goods_id ON transport_order(goods_id);
CREATE INDEX ix_schedule_goods_order_id ON schedule_goods(transport_order_id);
CREATE INDEX ix_inventory_transaction_order_id ON inventory_transaction(transport_order_id);
CREATE INDEX ix_payroll_advance_user_submitted ON payroll_advance(user_id, submitted_at);
