-- Safe schema upgrades for an existing TruckWeb database. This script is idempotent.
IF COL_LENGTH('app_users', 'email') IS NULL
    ALTER TABLE app_users ADD email NVARCHAR(320) NULL;

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'ux_app_users_email' AND object_id = OBJECT_ID('app_users'))
    CREATE UNIQUE INDEX ux_app_users_email ON app_users(email) WHERE email IS NOT NULL;

IF COL_LENGTH('app_users', 'online') IS NULL
    ALTER TABLE app_users ADD online BIT NOT NULL
        CONSTRAINT df_app_users_online DEFAULT 1;

IF OBJECT_ID('dbo.app_migration_history', 'U') IS NULL
    CREATE TABLE dbo.app_migration_history (
        migration_key VARCHAR(100) NOT NULL PRIMARY KEY,
        applied_at DATETIME2 NOT NULL CONSTRAINT df_app_migration_history_applied_at DEFAULT SYSUTCDATETIME()
    );

IF NOT EXISTS (
    SELECT 1 FROM dbo.app_migration_history
    WHERE migration_key = '20261123_set_existing_users_online'
)
    EXEC(N'UPDATE dbo.app_users SET online = 1;
        INSERT INTO dbo.app_migration_history (migration_key)
        VALUES (''20261123_set_existing_users_online'');');

IF COL_LENGTH('app_users', 'base_salary') IS NULL
    ALTER TABLE app_users ADD base_salary DECIMAL(14, 2) NOT NULL CONSTRAINT df_app_users_base_salary DEFAULT 0;

IF COL_LENGTH('transport_schedules', 'schedule_salary') IS NULL
    ALTER TABLE transport_schedules ADD schedule_salary DECIMAL(14, 2) NOT NULL CONSTRAINT df_schedule_salary DEFAULT 0;

IF COL_LENGTH('transport_schedules', 'start_at') IS NULL
    ALTER TABLE transport_schedules ADD start_at DATETIME2 NULL;

IF COL_LENGTH('transport_schedules', 'end_at') IS NULL
    ALTER TABLE transport_schedules ADD end_at DATETIME2 NULL;

IF COL_LENGTH('transport_schedules', 'route_id') IS NOT NULL
   AND EXISTS (
       SELECT 1 FROM sys.columns
       WHERE object_id = OBJECT_ID('transport_schedules')
         AND name = 'route_id'
         AND is_nullable = 0
   )
    ALTER TABLE transport_schedules ALTER COLUMN route_id UNIQUEIDENTIFIER NULL;

IF OBJECT_ID('user_setting', 'U') IS NULL
CREATE TABLE user_setting (
    id UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    user_id UNIQUEIDENTIFIER NOT NULL,
    setting_key VARCHAR(100) NOT NULL,
    setting_value NVARCHAR(2000) NOT NULL,
    CONSTRAINT uq_user_setting_user_key UNIQUE (user_id, setting_key),
    CONSTRAINT fk_user_setting_user FOREIGN KEY (user_id) REFERENCES app_users(id)
);

IF OBJECT_ID('payroll_advance', 'U') IS NULL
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

IF COL_LENGTH('payroll_advance', 'status') IS NULL
    ALTER TABLE payroll_advance ADD status VARCHAR(20) NOT NULL
        CONSTRAINT df_payroll_advance_status DEFAULT 'APPROVED';
IF COL_LENGTH('payroll_advance', 'submitted_at') IS NULL
    ALTER TABLE payroll_advance ADD submitted_at DATETIME2 NULL;
IF COL_LENGTH('payroll_advance', 'approved_at') IS NULL
    ALTER TABLE payroll_advance ADD approved_at DATETIME2 NULL;
IF NOT EXISTS (SELECT 1 FROM sys.check_constraints WHERE name = 'ck_payroll_advance_status')
    ALTER TABLE payroll_advance ADD CONSTRAINT ck_payroll_advance_status
        CHECK (status IN ('DRAFT', 'PENDING', 'APPROVED', 'REJECTED'));
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'ix_payroll_advance_user_submitted')
    CREATE INDEX ix_payroll_advance_user_submitted ON payroll_advance(user_id, submitted_at);

IF OBJECT_ID('schedule_expense_type', 'U') IS NULL
CREATE TABLE schedule_expense_type (
    id UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    name NVARCHAR(100) NOT NULL UNIQUE,
    active BIT NOT NULL CONSTRAINT df_schedule_expense_type_active DEFAULT 1
);

-- The old free-text expense type cannot be reliably associated with the new foreign key.
-- Clear the legacy operational data once, then let the normal seed runner repopulate it.
IF COL_LENGTH('expense', 'type') IS NOT NULL DELETE FROM expense;
IF COL_LENGTH('expense', 'type') IS NOT NULL DELETE FROM payroll_advance;
IF COL_LENGTH('expense', 'type') IS NOT NULL DELETE FROM inventory_transaction;
IF COL_LENGTH('expense', 'type') IS NOT NULL DELETE FROM transport_schedules;
IF COL_LENGTH('expense', 'type') IS NOT NULL DELETE FROM truck;
IF COL_LENGTH('expense', 'type') IS NOT NULL DELETE FROM route_template;
IF COL_LENGTH('expense', 'type') IS NOT NULL DELETE FROM schedule_expense_type;
IF COL_LENGTH('expense', 'type') IS NOT NULL AND OBJECT_ID('dbo.user_session', 'U') IS NOT NULL
    EXEC(N'DELETE FROM dbo.user_session');
IF COL_LENGTH('expense', 'type') IS NOT NULL DELETE FROM app_users;
IF COL_LENGTH('expense', 'type') IS NOT NULL ALTER TABLE expense DROP COLUMN type;
IF COL_LENGTH('expense', 'type_id') IS NULL
    ALTER TABLE expense ADD type_id UNIQUEIDENTIFIER NOT NULL;
IF COL_LENGTH('expense', 'type_id') IS NOT NULL
    AND NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'fk_expense_type')
    ALTER TABLE expense ADD CONSTRAINT fk_expense_type
        FOREIGN KEY (type_id) REFERENCES schedule_expense_type(id);

IF OBJECT_ID('locations', 'U') IS NULL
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

IF NOT EXISTS (SELECT 1 FROM locations WHERE location_name = N'Supplier A')
    INSERT INTO locations (id, location_name, province, status, address, location_type)
    VALUES ('10000000-0000-0000-0000-000000000001', N'Supplier A', N'Ha Noi', 'ACTIVE', N'Ba Dinh, Ha Noi', 'SUPPLIER');
IF NOT EXISTS (SELECT 1 FROM locations WHERE location_name = N'Supplier B')
    INSERT INTO locations (id, location_name, province, status, address, location_type)
    VALUES ('10000000-0000-0000-0000-000000000002', N'Supplier B', N'Da Nang', 'ACTIVE', N'Hai Chau, Da Nang', 'SUPPLIER');
IF NOT EXISTS (SELECT 1 FROM locations WHERE location_name = N'Supplier C')
    INSERT INTO locations (id, location_name, province, status, address, location_type)
    VALUES ('10000000-0000-0000-0000-000000000003', N'Supplier C', N'Ho Chi Minh City', 'ACTIVE', N'District 1, Ho Chi Minh City', 'SUPPLIER');
IF NOT EXISTS (SELECT 1 FROM locations WHERE location_name = N'Warehouse A')
    INSERT INTO locations (id, location_name, province, status, address, location_type)
    VALUES ('20000000-0000-0000-0000-000000000001', N'Warehouse A', N'Hai Phong', 'ACTIVE', N'Le Chan, Hai Phong', 'WAREHOUSE');
IF NOT EXISTS (SELECT 1 FROM locations WHERE location_name = N'Warehouse B')
    INSERT INTO locations (id, location_name, province, status, address, location_type)
    VALUES ('20000000-0000-0000-0000-000000000002', N'Warehouse B', N'Can Tho', 'ACTIVE', N'Ninh Kieu, Can Tho', 'WAREHOUSE');
IF NOT EXISTS (SELECT 1 FROM locations WHERE location_name = N'Warehouse C')
    INSERT INTO locations (id, location_name, province, status, address, location_type)
    VALUES ('20000000-0000-0000-0000-000000000003', N'Warehouse C', N'Binh Duong', 'ACTIVE', N'Thu Dau Mot, Binh Duong', 'WAREHOUSE');
IF NOT EXISTS (SELECT 1 FROM locations WHERE location_name = N'Customer A')
    INSERT INTO locations (id, location_name, province, status, address, location_type)
    VALUES ('30000000-0000-0000-0000-000000000001', N'Customer A', N'Hue', 'ACTIVE', N'Phu Hoi, Hue', 'CUSTOMER');
IF NOT EXISTS (SELECT 1 FROM locations WHERE location_name = N'Customer B')
    INSERT INTO locations (id, location_name, province, status, address, location_type)
    VALUES ('30000000-0000-0000-0000-000000000002', N'Customer B', N'Khanh Hoa', 'ACTIVE', N'Nha Trang, Khanh Hoa', 'CUSTOMER');
IF NOT EXISTS (SELECT 1 FROM locations WHERE location_name = N'Customer C')
    INSERT INTO locations (id, location_name, province, status, address, location_type)
    VALUES ('30000000-0000-0000-0000-000000000003', N'Customer C', N'Dong Nai', 'ACTIVE', N'Bien Hoa, Dong Nai', 'CUSTOMER');

IF OBJECT_ID('inventory_good', 'U') IS NULL AND OBJECT_ID('goods', 'U') IS NOT NULL
    EXEC sp_rename 'dbo.goods', 'inventory_good';

IF OBJECT_ID('inventory_good', 'U') IS NULL
CREATE TABLE inventory_good (
    id UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
    name NVARCHAR(200) NOT NULL UNIQUE,
    good_code NVARCHAR(100) NOT NULL CONSTRAINT uq_inventory_good_good_code UNIQUE,
    description NVARCHAR(1000) NULL
);
IF COL_LENGTH('inventory_good', 'good_code') IS NULL
    ALTER TABLE inventory_good ADD good_code NVARCHAR(100) NULL;
IF COL_LENGTH('inventory_good', 'description') IS NULL
    ALTER TABLE inventory_good ADD description NVARCHAR(1000) NULL;
UPDATE inventory_good
    SET good_code = CONCAT('GOOD-', REPLACE(CONVERT(VARCHAR(36), id), '-', ''))
    WHERE good_code IS NULL OR LTRIM(RTRIM(good_code)) = '';
ALTER TABLE inventory_good ALTER COLUMN good_code NVARCHAR(100) NOT NULL;
IF NOT EXISTS (
    SELECT 1 FROM sys.key_constraints
    WHERE parent_object_id = OBJECT_ID('inventory_good')
      AND name = 'uq_inventory_good_good_code'
)
    ALTER TABLE inventory_good
        ADD CONSTRAINT uq_inventory_good_good_code UNIQUE (good_code);
IF NOT EXISTS (SELECT 1 FROM inventory_good WHERE name = N'Diesel')
    INSERT INTO inventory_good (id, name, good_code, description)
    VALUES ('40000000-0000-0000-0000-000000000001', N'Diesel', N'DIESEL', N'Diesel fuel');

IF COL_LENGTH('route_template', 'origin_location_id') IS NULL
    ALTER TABLE route_template ADD origin_location_id UNIQUEIDENTIFIER NULL;
IF COL_LENGTH('route_template', 'destination_location_id') IS NULL
    ALTER TABLE route_template ADD destination_location_id UNIQUEIDENTIFIER NULL;

IF COL_LENGTH('route_template', 'origin') IS NOT NULL
    EXEC(N'UPDATE route_template
        SET origin_location_id = COALESCE(
            (SELECT TOP (1) l.id FROM locations l WHERE l.province = route_template.origin),
            (SELECT TOP (1) l.id FROM locations l WHERE l.location_name = N''Supplier A'')),
            destination_location_id = COALESCE(
            (SELECT TOP (1) l.id FROM locations l WHERE l.province = route_template.destination),
            (SELECT TOP (1) l.id FROM locations l WHERE l.location_name = N''Warehouse A''))');

IF COL_LENGTH('route_template', 'origin') IS NOT NULL
    ALTER TABLE route_template ALTER COLUMN origin_location_id UNIQUEIDENTIFIER NOT NULL;
IF COL_LENGTH('route_template', 'origin') IS NOT NULL
    ALTER TABLE route_template ALTER COLUMN destination_location_id UNIQUEIDENTIFIER NOT NULL;
IF COL_LENGTH('route_template', 'origin') IS NOT NULL
   AND NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'fk_route_template_origin_location')
    ALTER TABLE route_template ADD CONSTRAINT fk_route_template_origin_location
        FOREIGN KEY (origin_location_id) REFERENCES locations(id);
IF COL_LENGTH('route_template', 'origin') IS NOT NULL
   AND NOT EXISTS (SELECT 1 FROM sys.foreign_keys WHERE name = 'fk_route_template_destination_location')
    ALTER TABLE route_template ADD CONSTRAINT fk_route_template_destination_location
        FOREIGN KEY (destination_location_id) REFERENCES locations(id);
IF COL_LENGTH('route_template', 'origin') IS NOT NULL
    ALTER TABLE route_template DROP COLUMN origin;
IF COL_LENGTH('route_template', 'destination') IS NOT NULL
    ALTER TABLE route_template DROP COLUMN destination;

IF OBJECT_ID('inventory_transaction_legacy', 'U') IS NULL
   AND OBJECT_ID('inventory_transaction', 'U') IS NOT NULL
   AND COL_LENGTH('inventory_transaction', 'direction') IS NOT NULL
    EXEC sp_rename 'dbo.inventory_transaction', 'inventory_transaction_legacy';

IF OBJECT_ID('inventory_transaction', 'U') IS NOT NULL
   AND COL_LENGTH('inventory_transaction', 'goods_type') IS NOT NULL
    DROP TABLE inventory_transaction;

IF OBJECT_ID('inventory_transaction_legacy', 'U') IS NULL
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

IF OBJECT_ID('transport_order', 'U') IS NULL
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

IF OBJECT_ID('schedule_goods', 'U') IS NULL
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

IF OBJECT_ID('inventory_transaction', 'U') IS NULL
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

IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'ix_inventory_legacy_goods_id' AND object_id = OBJECT_ID('inventory_transaction_legacy'))
    CREATE INDEX ix_inventory_legacy_goods_id ON inventory_transaction_legacy(goods_id);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'ix_inventory_legacy_schedule_id' AND object_id = OBJECT_ID('inventory_transaction_legacy'))
    CREATE INDEX ix_inventory_legacy_schedule_id ON inventory_transaction_legacy(schedule_id);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'ix_transport_order_goods_id' AND object_id = OBJECT_ID('transport_order'))
    CREATE INDEX ix_transport_order_goods_id ON transport_order(goods_id);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'ix_schedule_goods_order_id' AND object_id = OBJECT_ID('schedule_goods'))
    CREATE INDEX ix_schedule_goods_order_id ON schedule_goods(transport_order_id);
IF NOT EXISTS (SELECT 1 FROM sys.indexes WHERE name = 'ix_inventory_transaction_order_id' AND object_id = OBJECT_ID('inventory_transaction'))
    CREATE INDEX ix_inventory_transaction_order_id ON inventory_transaction(transport_order_id);

INSERT INTO route_template (id, name, origin_location_id, destination_location_id, active)
SELECT NEWID(), CONCAT(origin.province, N' - ', destination.province),
       origin.id, destination.id, 1
FROM locations origin
CROSS JOIN locations destination
WHERE origin.status = 'ACTIVE'
  AND destination.status = 'ACTIVE'
  AND origin.id <> destination.id
  AND (
       (origin.location_type = 'SUPPLIER' AND destination.location_type IN ('WAREHOUSE', 'CUSTOMER'))
    OR (origin.location_type = 'WAREHOUSE' AND destination.location_type IN ('WAREHOUSE', 'CUSTOMER'))
    OR (origin.location_type = 'CUSTOMER' AND destination.location_type = 'SUPPLIER')
  )
  AND NOT EXISTS (
      SELECT 1 FROM route_template existing
      WHERE existing.origin_location_id = origin.id
        AND existing.destination_location_id = destination.id
  );
