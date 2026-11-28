// ============================================================
// controllers/chatController.js - Chatbot AI qua OpenAI
// ============================================================
const OpenAI = require('openai');
const { pool } = require('../config/database');

// Khởi tạo OpenAI client - API Key lấy từ biến môi trường
const openai = new OpenAI({
  apiKey: process.env.OPENAI_API_KEY,
});

// Hướng dẫn hệ thống cho chatbot
const SYSTEM_PROMPT = `Bạn là trợ lý AI thông minh hỗ trợ tài xế giao đồ ăn. 
Tên của bạn là "Trợ lý Giao Hàng". 
Bạn hỗ trợ tài xế trong các tình huống:

1. Hướng dẫn quy trình giao hàng (nhận đơn → lấy hàng → giao hàng → xác nhận)
2. Xử lý khi không tìm thấy địa chỉ khách hàng
3. Hướng dẫn khi khách không nghe điện thoại
4. Tư vấn khi khách yêu cầu hủy đơn
5. Xử lý khi nhà hàng chuẩn bị món chậm
6. Hỗ trợ các sự cố phát sinh trong quá trình giao hàng

Trả lời bằng tiếng Việt, ngắn gọn, thực tế và hữu ích.
Luôn thân thiện và chuyên nghiệp.
Nếu tình huống nghiêm trọng, hướng dẫn tài xế liên hệ hỗ trợ.`;

/**
 * POST /api/chat/message
 * Gửi tin nhắn và nhận phản hồi từ AI
 */
const sendMessage = async (req, res, next) => {
  try {
    const { message, session_id } = req.body;
    const driverId = req.driver.id;

    if (!message || message.trim() === '') {
      return res.status(400).json({
        success: false,
        message: 'Tin nhắn không được để trống.',
      });
    }

    // Lấy lịch sử hội thoại gần đây (tối đa 10 tin)
    const [history] = await pool.query(
      `SELECT role, content FROM chat_messages 
       WHERE driver_id = ? AND session_id = ?
       ORDER BY created_at ASC
       LIMIT 10`,
      [driverId, session_id || 'default']
    );

    // Xây dựng messages cho OpenAI
    const messages = [
      { role: 'system', content: SYSTEM_PROMPT },
      ...history.map((h) => ({ role: h.role, content: h.content })),
      { role: 'user', content: message.trim() },
    ];

    // Lưu tin nhắn của tài xế
    const sessionId = session_id || `session_${driverId}_${Date.now()}`;
    await pool.query(
      `INSERT INTO chat_messages (driver_id, session_id, role, content) 
       VALUES (?, ?, 'user', ?)`,
      [driverId, sessionId, message.trim()]
    );

    // Gọi OpenAI API
    let aiResponse;
    try {
      const completion = await openai.chat.completions.create({
        model: process.env.OPENAI_MODEL || 'gpt-3.5-turbo',
        messages,
        max_tokens: 500,
        temperature: 0.7,
      });
      aiResponse = completion.choices[0].message.content;
    } catch (aiError) {
      console.error('Lỗi OpenAI:', aiError.message);
      // Fallback khi không có API key hoặc lỗi
      aiResponse = getFallbackResponse(message);
    }

    // Lưu phản hồi của AI
    await pool.query(
      `INSERT INTO chat_messages (driver_id, session_id, role, content) 
       VALUES (?, ?, 'assistant', ?)`,
      [driverId, sessionId, aiResponse]
    );

    res.json({
      success: true,
      data: {
        session_id: sessionId,
        message: aiResponse,
        timestamp: new Date().toISOString(),
      },
    });
  } catch (error) {
    next(error);
  }
};

/**
 * GET /api/chat/history
 * Lấy lịch sử hội thoại
 */
const getChatHistory = async (req, res, next) => {
  try {
    const driverId = req.driver.id;
    const { session_id } = req.query;

    let query = `SELECT id, session_id, role, content, created_at 
                 FROM chat_messages WHERE driver_id = ?`;
    const params = [driverId];

    if (session_id) {
      query += ' AND session_id = ?';
      params.push(session_id);
    }

    query += ' ORDER BY created_at DESC LIMIT 50';

    const [messages] = await pool.query(query, params);

    res.json({
      success: true,
      data: { messages: messages.reverse() },
    });
  } catch (error) {
    next(error);
  }
};

/**
 * DELETE /api/chat/history
 * Xóa lịch sử hội thoại
 */
const clearChatHistory = async (req, res, next) => {
  try {
    const { session_id } = req.query;
    const params = [req.driver.id];
    let query = 'DELETE FROM chat_messages WHERE driver_id = ?';

    if (session_id) {
      query += ' AND session_id = ?';
      params.push(session_id);
    }

    await pool.query(query, params);
    res.json({ success: true, message: 'Đã xóa lịch sử hội thoại.' });
  } catch (error) {
    next(error);
  }
};

/**
 * Phản hồi dự phòng khi không có OpenAI
 */
function getFallbackResponse(message) {
  const lowerMsg = message.toLowerCase();

  if (lowerMsg.includes('địa chỉ') || lowerMsg.includes('không tìm thấy')) {
    return 'Nếu bạn không tìm thấy địa chỉ, hãy:\n1. Gọi điện cho khách để xác nhận địa chỉ chính xác\n2. Nhắn tin cho khách gửi vị trí trên bản đồ\n3. Hỏi các landmark gần đó để định hướng\n4. Nếu vẫn không được, liên hệ tổng đài hỗ trợ.';
  }

  if (lowerMsg.includes('không nghe') || lowerMsg.includes('không bắt máy')) {
    return 'Khi khách không nghe điện:\n1. Gọi lại 2-3 lần, mỗi lần cách nhau 2 phút\n2. Nhắn tin SMS thông báo bạn đã đến\n3. Chờ tại địa điểm 10 phút\n4. Nếu vẫn không liên lạc được, báo cáo qua ứng dụng để xin hủy đơn.';
  }

  if (lowerMsg.includes('hủy') || lowerMsg.includes('cancel')) {
    return 'Quy trình xử lý hủy đơn:\n1. Nếu khách muốn hủy trước khi lấy hàng: Báo về ứng dụng để xử lý\n2. Nếu khách muốn hủy sau khi đã lấy hàng: Không thể hủy, cần giao hoàn\n3. Liên hệ bộ phận hỗ trợ nếu có vấn đề phát sinh.';
  }

  if (lowerMsg.includes('nhà hàng') || lowerMsg.includes('chậm') || lowerMsg.includes('chờ lâu')) {
    return 'Khi nhà hàng chuẩn bị chậm:\n1. Thông báo cho khách biết sẽ trễ\n2. Yêu cầu nhà hàng ưu tiên đơn của bạn\n3. Nếu chờ quá 20 phút, báo cáo qua ứng dụng\n4. Có thể yêu cầu bồi thường thời gian chờ.';
  }

  return 'Xin chào! Tôi là trợ lý giao hàng của bạn. Tôi có thể hỗ trợ bạn về:\n• Quy trình giao hàng\n• Xử lý sự cố với khách hàng\n• Vấn đề với nhà hàng\n• Các tình huống khẩn cấp\n\nBạn cần hỗ trợ gì?';
}

module.exports = { sendMessage, getChatHistory, clearChatHistory };
