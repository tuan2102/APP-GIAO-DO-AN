// ============================================================
// scripts/seed_sample_orders.js - Tạo đơn hàng mẫu để thử tính năng "quét đơn gần bạn"
//
//   npm run seed:orders         -> tạo đơn mẫu đang chờ nhận quanh TP.HCM (mỗi quán 1 đơn)
//   npm run seed:orders:clear   -> xoá toàn bộ đơn mẫu và quán mẫu do script tạo
//
// Dữ liệu mẫu trông như dữ liệu thật; được đánh dấu bằng cột ẩn is_sample = 1
// (app không hiển thị cột này) để có thể xoá sạch khi cần.
// Vị trí tham chiếu: trung tâm Quận 1 (10.7769, 106.7009) - trùng vị trí GPS giả lập của máy ảo.
// ============================================================
const path = require('path');
require('dotenv').config({ path: path.join(__dirname, '..', '.env') });
const mysql = require('mysql2/promise');

// Quán mẫu ở xa trung tâm để thấy khác biệt giữa bán kính 5km và 10km
const SAMPLE_RESTAURANTS = [
  { name: 'Cơm Gà Phú Mỹ Hưng', phone: '0901000001', address: '25 Nguyễn Lương Bằng, Tân Phú, Quận 7, TP.HCM', lat: 10.7296, lng: 106.7218, category: 'Cơm' },      // ~5.7km
  { name: 'Bún Chả Gò Vấp', phone: '0901000002', address: '410 Quang Trung, Phường 10, Gò Vấp, TP.HCM', lat: 10.8387, lng: 106.6653, category: 'Bún' },               // ~7.9km
  { name: 'Hủ Tiếu Thủ Đức', phone: '0901000003', address: '66 Võ Văn Ngân, Linh Chiểu, Thủ Đức, TP.HCM', lat: 10.8231, lng: 106.7609, category: 'Hủ tiếu' },      // ~8.3km
  { name: 'Lẩu Bò Bình Chánh', phone: '0901000004', address: 'C12/5 Quốc lộ 1A, Tân Kiên, Bình Chánh, TP.HCM', lat: 10.688, lng: 106.593, category: 'Lẩu' },        // ~15km (ngoài 10km)
];

// Địa chỉ giao hàng theo khu vực của quán
const ADDRESSES = {
  'Quận 1': ['45 Nguyễn Huệ, Bến Nghé, Quận 1', '12 Lý Tự Trọng, Bến Nghé, Quận 1', '150 Trần Hưng Đạo, Nguyễn Cư Trinh, Quận 1', '9 Thái Văn Lung, Bến Nghé, Quận 1'],
  'Quận 3': ['210 Võ Văn Tần, Phường 5, Quận 3', '35 Trần Quốc Thảo, Phường 7, Quận 3', '72 Cách Mạng Tháng 8, Phường 6, Quận 3'],
  'Quận 5': ['320 An Dương Vương, Phường 4, Quận 5', '18 Trần Phú, Phường 7, Quận 5', '95 Hùng Vương, Phường 9, Quận 5'],
  'Quận 7': ['56 Nguyễn Thị Thập, Tân Phú, Quận 7', '102 Lê Văn Lương, Tân Hưng, Quận 7', '15 Huỳnh Tấn Phát, Tân Thuận Đông, Quận 7'],
  'Gò Vấp': ['221 Phan Văn Trị, Phường 11, Gò Vấp', '48 Nguyễn Oanh, Phường 17, Gò Vấp', '130 Lê Đức Thọ, Phường 6, Gò Vấp'],
  'Thủ Đức': ['14 Đặng Văn Bi, Bình Thọ, Thủ Đức', '77 Kha Vạn Cân, Linh Đông, Thủ Đức', '201 Lê Văn Việt, Hiệp Phú, Thủ Đức'],
  'Bình Chánh': ['36 Nguyễn Hữu Trí, Tân Túc, Bình Chánh', '89 Đinh Đức Thiện, Bình Chánh', '12 Trần Đại Nghĩa, Tân Kiên, Bình Chánh'],
};

const NOTES = [
  'Gọi trước khi giao giúp mình',
  'Ít cay, nhiều rau',
  'Giao tới sảnh chung cư, gọi mình xuống lấy',
  'Không lấy đũa muỗng nhựa',
  null,
  null,
];

const CUSTOMERS = [
  ['Nguyễn Minh Khoa', '0912000001'], ['Trần Thu Hà', '0912000002'], ['Lê Quốc Bảo', '0912000003'],
  ['Phạm Ngọc Lan', '0912000004'], ['Võ Thanh Tâm', '0912000005'], ['Đặng Gia Huy', '0912000006'],
  ['Bùi Khánh Linh', '0912000007'],
];

const DISHES = [
  ['Cơm sườn nướng', 45000], ['Bún bò đặc biệt', 55000], ['Phở tái nạm', 60000],
  ['Hủ tiếu Nam Vang', 50000], ['Cơm gà xối mỡ', 48000], ['Trà sữa trân châu', 35000],
];

const pick = (arr) => arr[Math.floor(Math.random() * arr.length)];

async function connect() {
  return mysql.createConnection({
    host: process.env.DB_HOST || 'localhost',
    port: parseInt(process.env.DB_PORT) || 3306,
    user: process.env.DB_USER || 'root',
    password: process.env.DB_PASSWORD || '',
    database: process.env.DB_NAME || 'food_delivery_db',
  });
}

/** Cột ẩn is_sample để đánh dấu dữ liệu mẫu (thêm nếu chưa có) */
async function ensureSampleColumns(db) {
  for (const table of ['orders', 'restaurants']) {
    const [cols] = await db.query(
      `SELECT 1 FROM information_schema.COLUMNS
       WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = 'is_sample'`,
      [table]
    );
    if (!cols.length) {
      await db.query(
        `ALTER TABLE ${table} ADD COLUMN is_sample TINYINT(1) NOT NULL DEFAULT 0 COMMENT 'Dữ liệu mẫu do script tạo'`
      );
    }
  }
}

/** Địa chỉ giao hàng ngẫu nhiên cùng khu vực với quán */
function addressNear(restaurantAddress) {
  const area = Object.keys(ADDRESSES).find((k) => (restaurantAddress || '').includes(k)) || 'Quận 1';
  return `${pick(ADDRESSES[area])}, TP.HCM`;
}

/** Lệch toạ độ một khoảng ~km theo hướng ngẫu nhiên (vị trí khách quanh quán) */
function offset(lat, lng, km) {
  const angle = Math.random() * 2 * Math.PI;
  const dLat = (km * Math.cos(angle)) / 111;
  const dLng = (km * Math.sin(angle)) / (111 * Math.cos((lat * Math.PI) / 180));
  return [+(lat + dLat).toFixed(6), +(lng + dLng).toFixed(6)];
}

/** yyMMdd của một ngày (giờ Việt Nam) */
function dateCode(date) {
  const d = new Date(new Date(date).getTime() + 7 * 3600 * 1000);
  return d.toISOString().slice(2, 10).replace(/-/g, '');
}

/**
 * Chuyển dữ liệu mẫu kiểu cũ (mã DEMO..., quán "(Demo)", địa chỉ "Địa chỉ demo...")
 * sang dạng giống thật. Chạy lại nhiều lần vẫn an toàn.
 */
async function upgradeOldSampleData(db) {
  await db.query("UPDATE restaurants SET is_sample = 1 WHERE name LIKE '%(Demo)%'");
  const [renamed] = await db.query(
    "UPDATE restaurants SET name = TRIM(REPLACE(name, '(Demo)', '')) WHERE name LIKE '%(Demo)%'"
  );

  const [oldOrders] = await db.query(
    `SELECT o.id, o.order_code, o.created_at, o.note, o.delivery_address, r.address AS restaurant_address
     FROM orders o LEFT JOIN restaurants r ON r.id = o.restaurant_id
     WHERE o.order_code LIKE 'DEMO%' OR o.delivery_address LIKE '%demo%' OR o.note LIKE '%demo%'`
  );
  for (const o of oldOrders) {
    const code = o.order_code.startsWith('DEMO')
      ? `DH${dateCode(o.created_at)}${o.order_code.slice(-5)}`
      : o.order_code;
    const address = /demo/i.test(o.delivery_address || '') ? addressNear(o.restaurant_address) : o.delivery_address;
    const note = /demo/i.test(o.note || '') ? pick(NOTES) : o.note;
    await db.query(
      'UPDATE orders SET is_sample = 1, order_code = ?, delivery_address = ?, note = ? WHERE id = ?',
      [code, address, note, o.id]
    );
  }
  await db.query("UPDATE order_history SET note = 'Đơn hàng được tạo' WHERE note LIKE '%demo%'");

  if (oldOrders.length || renamed.affectedRows) {
    console.log(`✏️  Đã đổi ${oldOrders.length} đơn và ${renamed.affectedRows} quán sang dạng giống thật (bỏ chữ "demo").`);
  }
}

/**
 * Gắn món của đơn mẫu vào thực đơn (menu_items) của đúng quán đó.
 * Nhờ vậy màn hình chi tiết đơn luôn có tên món, và món nằm trong thực đơn quán như thật.
 */
async function linkSampleItemsToMenu(db) {
  const [rows] = await db.query(
    `SELECT od.id, od.item_name, od.unit_price, o.restaurant_id
     FROM order_details od JOIN orders o ON o.id = od.order_id
     WHERE o.is_sample = 1 AND od.menu_item_id IS NULL AND od.item_name IS NOT NULL AND od.item_name <> ''`
  );
  let linked = 0;
  for (const row of rows) {
    const [menu] = await db.query(
      'SELECT id FROM menu_items WHERE restaurant_id = ? AND name = ? LIMIT 1',
      [row.restaurant_id, row.item_name]
    );
    let menuItemId = menu.length ? menu[0].id : null;
    if (!menuItemId) {
      const [ins] = await db.query(
        'INSERT INTO menu_items (restaurant_id, name, price, category) VALUES (?, ?, ?, ?)',
        [row.restaurant_id, row.item_name, row.unit_price, 'Món chính']
      );
      menuItemId = ins.insertId;
    }
    await db.query('UPDATE order_details SET menu_item_id = ? WHERE id = ?', [menuItemId, row.id]);
    linked++;
  }
  if (linked) console.log(`🍽  Đã gắn ${linked} món của đơn mẫu vào thực đơn của quán.`);
}

/** Gộp các dòng trùng món trong cùng một đơn mẫu (VD 2 dòng "x1 Hủ tiếu" -> 1 dòng "x2 Hủ tiếu") */
async function mergeDuplicateSampleItems(db) {
  const [dups] = await db.query(
    `SELECT od.order_id, od.item_name, MIN(od.id) AS keep_id,
            SUM(od.quantity) AS qty, SUM(od.total_price) AS total, COUNT(*) AS n
     FROM order_details od JOIN orders o ON o.id = od.order_id
     WHERE o.is_sample = 1
     GROUP BY od.order_id, od.item_name HAVING COUNT(*) > 1`
  );
  for (const d of dups) {
    await db.query('UPDATE order_details SET quantity = ?, total_price = ? WHERE id = ?', [d.qty, d.total, d.keep_id]);
    await db.query(
      'DELETE FROM order_details WHERE order_id = ? AND item_name = ? AND id <> ?',
      [d.order_id, d.item_name, d.keep_id]
    );
  }
  if (dups.length) console.log(`🔗 Đã gộp ${dups.length} dòng món bị trùng trong đơn mẫu.`);
}

async function clearSamples(db) {
  const [orders] = await db.query('SELECT id FROM orders WHERE is_sample = 1');
  const ids = orders.map((o) => o.id);
  if (ids.length) {
    await db.query('DELETE FROM notifications WHERE order_id IN (?)', [ids]);
    await db.query('UPDATE earnings SET order_id = NULL WHERE order_id IN (?)', [ids]);
    await db.query('DELETE FROM orders WHERE id IN (?)', [ids]); // order_details, order_history xoá theo CASCADE
  }
  const [r] = await db.query(
    'DELETE FROM restaurants WHERE is_sample = 1 AND id NOT IN (SELECT restaurant_id FROM orders)'
  );
  console.log(`🧹 Đã xoá ${ids.length} đơn mẫu và ${r.affectedRows} quán mẫu.`);
}

async function seedSamples(db) {
  // 1) Quán mẫu (nếu chưa có)
  for (const rest of SAMPLE_RESTAURANTS) {
    const [exists] = await db.query('SELECT id FROM restaurants WHERE name = ?', [rest.name]);
    if (!exists.length) {
      await db.query(
        'INSERT INTO restaurants (name, phone, address, lat, lng, category, rating, is_sample) VALUES (?, ?, ?, ?, ?, ?, 4.5, 1)',
        [rest.name, rest.phone, rest.address, rest.lat, rest.lng, rest.category]
      );
    }
  }

  // 2) Mỗi quán đang hoạt động có 1 đơn chờ nhận
  const [restaurants] = await db.query(
    "SELECT id, name, address, lat, lng FROM restaurants WHERE status = 'active' AND lat IS NOT NULL AND lng IS NOT NULL"
  );

  const now = new Date();
  const stamp = dateCode(now) + String(now.getMinutes()).padStart(2, '0') + String(now.getSeconds()).padStart(2, '0');
  let created = 0;
  for (const [i, rest] of restaurants.entries()) {
    const [customerName, customerPhone] = CUSTOMERS[i % CUSTOMERS.length];
    const [dLat, dLng] = offset(Number(rest.lat), Number(rest.lng), 1 + Math.random() * 2.5);
    const first = pick(DISHES);
    const items = [first, pick(DISHES.filter((d) => d !== first))]; // 2 món khác nhau
    const qty = [1 + Math.floor(Math.random() * 2), 1];
    const subtotal = items[0][1] * qty[0] + items[1][1] * qty[1];
    const deliveryFee = 15000 + Math.floor(Math.random() * 4) * 5000;

    const [ins] = await db.query(
      `INSERT INTO orders (order_code, restaurant_id, customer_name, customer_phone,
         pickup_address, delivery_address, pickup_lat, pickup_lng, delivery_lat, delivery_lng,
         subtotal, delivery_fee, total_amount, status, note, is_sample)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'pending', ?, 1)`,
      [
        `DH${stamp}${String(i).padStart(2, '0')}`, rest.id, customerName, customerPhone,
        rest.address, addressNear(rest.address),
        rest.lat, rest.lng, dLat, dLng,
        subtotal, deliveryFee, subtotal + deliveryFee, pick(NOTES),
      ]
    );

    for (let k = 0; k < items.length; k++) {
      await db.query(
        'INSERT INTO order_details (order_id, item_name, quantity, unit_price, total_price) VALUES (?, ?, ?, ?, ?)',
        [ins.insertId, items[k][0], qty[k], items[k][1], items[k][1] * qty[k]]
      );
    }
    await db.query(
      "INSERT INTO order_history (order_id, status, note) VALUES (?, 'pending', 'Đơn hàng được tạo')",
      [ins.insertId]
    );
    created++;
  }
  console.log(`✅ Đã tạo ${created} đơn mẫu đang chờ nhận (mỗi quán 1 đơn).`);
}

(async () => {
  const db = await connect();
  try {
    await ensureSampleColumns(db);
    await upgradeOldSampleData(db);
    if (process.argv.includes('--clear')) {
      await clearSamples(db);
    } else {
      if (!process.argv.includes('--upgrade-only')) await seedSamples(db);
      await mergeDuplicateSampleItems(db);
      await linkSampleItemsToMenu(db);
    }
  } finally {
    await db.end();
  }
})().catch((err) => {
  console.error('❌ Lỗi:', err.message);
  process.exit(1);
});
