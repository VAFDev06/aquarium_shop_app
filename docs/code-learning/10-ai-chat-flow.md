# 10 — LUỒNG TRÍ TUỆ NHÂN TẠO GEMINI 2.5 FLASH (AI CHATBOT & VISION RECOGNITION)

---

## 1. Tổng quan Kiến trúc Tích hợp AI

Dự án Midori Mart tích hợp mô hình ngôn ngữ lớn và thị giác máy tính thế hệ mới của Google: **Gemini 2.5 Flash** (`gemini-2.5-flash:generateContent`). Phân hệ AI giải quyết 2 bài toán thực tế:

1. **Trợ lý Bán hàng Ảo (Grounded RAG Chatbot)**:
   - Chatbot không bị ảo giác ("hallucination"), không bịa đặt sản phẩm hay giá tiền.
   - Trước khi gửi câu hỏi của khách hàng tới Google Gemini, Backend tự động truy vấn CSDL lấy toàn bộ danh mục sản phẩm đang kinh doanh (`repository.getAllProducts()`) và nhúng thẳng vào **System Prompt**.
2. **Nhận diện Sản phẩm qua Ảnh chụp (Multimodal Vision)**:
   - Khách lưu trú tại khách sạn thấy một lon nước hoặc gói bánh nhưng không biết tiếng địa phương hoặc không biết tên sản phẩm trên app.
   - Khách chỉ cần mở Camera trên app hoặc chọn ảnh từ thư viện, mô hình đa phương thức Gemini sẽ đối chiếu hình ảnh với danh sách hàng hóa trong kho để tìm ra sản phẩm chính xác.

---

## 2. Luồng Trợ lý Tư vấn Sản phẩm (RAG Chatbot Flow)

### A. Sơ đồ tuần tự

```mermaid
sequenceDiagram
    autonumber
    actor Customer as Khách hàng
    participant AIChatUI as AIChatFragment (BottomSheet)
    participant AIVM as AIChatViewModel
    participant Retrofit as RetrofitClient
    participant AICtrl as AIChatController
    participant GeminiSrv as GeminiService
    participant Repo as productRepositoryImpl
    participant GeminiAPI as Google Generative AI API

    Customer->>AIChatUI: Nhập: "Tôi muốn mua đồ uống giải khát không cồn"
    AIChatUI->>AIVM: sendMessage(text)
    AIVM->>Retrofit: askAIBot(AIChatRequest)
    Retrofit->>AICtrl: POST /api/ai-chat/ask
    AICtrl->>GeminiSrv: askAI(message, language="vi")
    GeminiSrv->>Repo: getAllProducts()
    Repo-->>GeminiSrv: Trả về danh sách tên, giá, số lượng tồn kho
    Note over GeminiSrv: Đóng gói System Prompt (RAG Context)
    GeminiSrv->>GeminiAPI: POST https://generativelanguage.googleapis.com/.../gemini-2.5-flash:generateContent
    GeminiAPI-->>GeminiSrv: JSON Response chứa nội dung tư vấn
    GeminiSrv-->>AICtrl: Chuỗi trả lời văn bản
    AICtrl-->>Retrofit: 200 OK {"reply": "..."}
    Retrofit-->>AIVM: Cập nhật tin nhắn
    AIVM-->>AIChatUI: Hiển thị bong bóng chat của AI
```

---

### B. Giải mã Kỹ thuật Prompt Engineering tại [`GeminiService.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Service/GeminiService.java)

Đoạn mã nạp dữ liệu kho thực tế vào câu lệnh mớm cho AI:

```java
public String askAI(String userMessage, String language) {
    // 1. Lấy dữ liệu kho hàng thực tế từ MySQL
    List<productAiEntity> listProducts = repository.getAllProducts();

    StringBuilder shopData = new StringBuilder();
    for (productAiEntity p : listProducts) {
        shopData.append("- Product Name: ").append(p.getName()).append("\n")
                .append("  + Category: ").append(p.getCategoryName()).append("\n")
                .append("  + Price: ").append(p.getPrice()).append(" VND\n")
                .append("  + Stock: ").append(p.getQuantity()).append(" items\n")
                .append("  + Description: ").append(p.getDescription()).append("\n\n");
    }

    // 2. Chỉ định ngôn ngữ trả lời theo thiết lập của ứng dụng
    String langInstruction = "vi".equalsIgnoreCase(language) 
            ? "Hãy trả lời bằng Tiếng Việt." 
            : "Please respond in English.";

    // 3. System Prompt với các quy tắc vàng chống bịa đặt
    String systemPrompt =
            "You are an extremely professional and friendly sales consultant of Midori Convenience Store. "
            + "Your task is to advise customers based on the PRODUCT LIST below.\n\n"
            + "MANDATORY RULES:\n"
            + "1. NEVER make up products, prices, or benefits not in the list.\n"
            + "2. If stock = 0, inform customer it's out of stock and suggest alternatives.\n"
            + "3. If the product isn't available, apologize and introduce what is available.\n"
            + "4. Keep answers concise, friendly, and well-formatted.\n\n"
            + "--- PRODUCT LIST START ---\n"
            + shopData.toString()
            + "--- PRODUCT LIST END ---\n\n"
            + langInstruction + "\n"
            + "Customer said: '" + userMessage + "'\n"
            + "Your response:";

    return callGeminiText(systemPrompt);
}
```

---

## 3. Luồng Nhận diện Sản phẩm qua Camera / Thư viện (Multimodal Vision Flow)

### A. Quy trình phía Android Client ([`AIChatFragment.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/chat/AIChatFragment.kt))
1. Người dùng bấm vào biểu tượng chiếc Camera (`btnCameraScan`).
2. Hộp thoại hiện lên cho phép chọn:
   - **Chụp ảnh mới**: Sử dụng `ActivityResultContracts.TakePicturePreview()`.
   - **Chọn từ Bộ sưu tập**: Sử dụng `ActivityResultContracts.PickVisualMedia()`.
3. Ảnh sau khi chụp được nén sang định dạng JPEG (`ByteArrayOutputStream`).
4. Tạo `MultipartBody.Part.createFormData("image", "camera_snap.jpg", requestBody)`.
5. Gửi tới API: `POST /api/ai/recognize-image`.

### B. Quy trình phía Backend ([`AIImageController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/AIImageController.java) & `GeminiService.java`)
1. Backend nhận mảng byte của tệp ảnh: `byte[] imageBytes = file.getBytes()`.
2. Mã hóa sang định dạng chuỗi **Base64**:
   ```java
   String base64Image = Base64.getEncoder().encodeToString(imageBytes);
   ```
3. Xây dựng cấu trúc dữ liệu đa phương thức (Multimodal Payload) gửi tới Gemini:
   - Phần 1 (Text Part): Danh sách ID và Tên sản phẩm trong siêu thị kèm câu lệnh:
     *"Look at this image. From the following product list, identify which products appear in or match this image. Return ONLY a comma-separated list of matching product IDs (numbers)."*
   - Phần 2 (Inline Data Part):
     ```json
     {
       "inlineData": {
         "mimeType": "image/jpeg",
         "data": "<chuỗi Base64 của bức ảnh>"
       }
     }
     ```
4. Gemini 2.5 Flash phân tích hình ảnh và trả về danh sách ID (ví dụ: `"3, 7"`).
5. Backend tách chuỗi, truy vấn MySQL lấy đầy đủ thông tin của sản phẩm số 3 và số 7:
   ```sql
   SELECT p.*, (SELECT image_path FROM product_images WHERE product_id = p.id LIMIT 1) as image
   FROM products p WHERE p.id IN (3, 7)
   ```
6. Trả về cho Android: Một hộp thoại hiển thị thẻ sản phẩm gồm ảnh, tên, giá bán và nút **"Xem chi tiết"** để khách hàng thêm ngay vào giỏ!
