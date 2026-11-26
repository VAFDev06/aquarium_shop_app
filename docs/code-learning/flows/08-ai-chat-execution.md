# LUỒNG THỰC THI 08: TRỢ LÝ AI CHATBOT VÀ NHẬN DIỆN HÌNH ẢNH CAMERA (GEMINI 2.5 FLASH RAG & MULTIMODAL VISION)

> **Phạm vi phân tích:** Luồng hoạt động của 2 tính năng AI thông minh nhất trong ứng dụng:
> 1. **Chatbot Tư vấn Bán hàng RAG (Retrieval-Augmented Generation):** Người dùng nhắn tin hỏi đáp, hệ thống tự động truy vấn danh mục sản phẩm thời gian thực trong cơ sở dữ liệu (`products`), bơm vào System Prompt để chống ảo giác (Hallucination Prevention) và gọi mô hình `gemini-2.5-flash` phản hồi bằng Tiếng Việt hoặc Tiếng Anh.
> 2. **Nhận diện Sản phẩm qua Camera / Thư viện (Multimodal Vision):** Người dùng chụp ảnh con cá hoặc bao thức ăn, ảnh được nén Base64 gửi trong cấu trúc `inline_data` đến Gemini 2.5 Flash kèm danh sách ID sản phẩm; Gemini nhận diện và trả về ID trùng khớp; Backend truy vấn chi tiết sản phẩm và mở Dialog trực tiếp để người dùng bấm "Xem sản phẩm" điều hướng đến `ProductDetailFragment`.
> **Mã nguồn khảo sát:**
> - Android UI: [`AIChatFragment.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/chat/AIChatFragment.kt), [`HomeFragment.kt:254`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/home/HomeFragment.kt#L254)
> - Android ViewModel: [`AIChatViewModel.kt`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/viewmodel/AIChatViewModel.kt)
> - Backend Controllers: [`AIChatController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/AIChatController.java), [`AIImageController.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/AIImageController.java)
> - Backend AI Service: [`GeminiService.java`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Service/GeminiService.java)
> - Database Tables: `products`, `categories`, `product_images`.

---

## Phần A — Thao tác khởi đầu

### 1. Bảng thao tác của người dùng trong luồng AI

| Thao tác người dùng | Giao diện tiếp nhận | Sự kiện kích hoạt | Function đầu tiên | Mục đích |
|---|---|---|---|---|
| **Mở Chatbot AI** | Nút FAB Chat tròn nổi trên `HomeFragment` | Click `binding.fabAIChat` | `findNavController().navigate(action_nav_home_to_AIChatFragment)` | Mở BottomSheetDialogFragment chiếm 90% màn hình |
| **Gửi câu hỏi tư vấn** | Ô nhập chat `etMessageInput` | Nhấn icon Gửi `btnSend` | `viewModel.sendMessage(msg)` | Gửi câu hỏi văn bản lên server |
| **Chụp ảnh tìm sản phẩm**| Nút máy ảnh `btnCameraScan` | Nhấn icon Camera | `showImageSourceDialog()` -> `takePictureLauncher` | Bật Camera chụp vật phẩm |
| **Chọn ảnh từ Gallery** | Menu "Search by Image" | Chọn "Choose from Gallery" | `pickGalleryLauncher.launch(...)` | Lấy ảnh từ album điện thoại |
| **Xem chi tiết sản phẩm tìm được**| Dialog kết quả AI | Nhấn nút "View Product" | `findNavController().navigate(action_AIChatFragment_to_productDetailFragment)` | Mở trang mua hàng của sản phẩm được nhận diện |

### 2. Khai báo sự kiện thực tế trong Android

Tại [`HomeFragment.kt:254-297`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/home/HomeFragment.kt#L254-L297):
```kotlin
// Nút FAB AI Chat có thể kéo thả di chuyển tự do trên màn hình (Draggable FAB)
binding.fabAIChat.setOnClickListener {
    findNavController().navigate(R.id.action_nav_home_to_AIChatFragment)
}
```

Tại [`AIChatFragment.kt:126-137`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/chat/AIChatFragment.kt#L126-L137):
```kotlin
binding.btnSend.setOnClickListener {
    val msg = binding.etMessageInput.text.toString().trim()
    if (msg.isNotEmpty()) {
        viewModel.sendMessage(msg)
        binding.etMessageInput.text.clear()
    }
}

binding.btnCameraScan.setOnClickListener {
    showImageSourceDialog()
}
```

---

## Phần B — Call Stack và thứ tự thực thi

### 1. Bảng chuỗi lời gọi hàm luồng Text Chatbot (RAG)

| Bước | File | Class | Function | Được gọi từ đâu? | Mục đích |
|---|---|---|---|---|---|
| **1** | `AIChatFragment.kt:129` | `AIChatFragment` | `viewModel.sendMessage(msg)` | Bấm nút Send | Thêm tin nhắn User vào list, gọi coroutine |
| **2** | `AIChatViewModel.kt:28` | `AIChatViewModel` | `repository.askAI(msg, language)` | ViewModel Scope | Gửi HTTP POST `/api/ai-chat/ask` |
| **3** | `AIChatController.java:18` | `AIChatController` | `askBot(@RequestBody Map request)` | Spring MVC Dispatcher | Lấy `message` và `language`, chuyển sang Service |
| **4** | `GeminiService.java:32` | `GeminiService` | `askAI(userMessage, language)` | AIChatController | **RAG:** Truy vấn toàn bộ tồn kho và giá trong DB |
| **5** | `GeminiService.java:55` | `GeminiService` | Lắp ghép `systemPrompt` | GeminiService | Bơm dữ liệu kho vào danh sách chỉ dẫn bắt buộc |
| **6** | `GeminiService.java:167` | `GeminiService` | `callGeminiText(prompt)` | GeminiService | Gửi HTTP POST đến Google Gemini 2.5 Flash API |
| **7** | `AIChatViewModel.kt:38` | `AIChatViewModel` | `_messages.value = ...` | Nhận kết quả reply | Thêm tin nhắn Bot vào danh sách LiveData |
| **8** | `AIChatFragment.kt:107` | `AIChatFragment` | `aiChatAdapter.submitList(...)` | LiveData Observer | Hiển thị bong bóng chat và tự cuộn xuống cuối |

### 2. Bảng chuỗi lời gọi hàm luồng Multimodal Vision (Camera Scan)

| Bước | File | Class | Function | Được gọi từ đâu? | Mục đích |
|---|---|---|---|---|---|
| **1** | `AIChatFragment.kt:175` | `AIChatFragment` | `processImageForRecognition(bitmap)` | Xác nhận Dialog xem trước ảnh | Nén JPEG byte array, bọc vào `MultipartBody.Part` |
| **2** | `AIImageController.java:27` | `AIImageController` | `recognizeImage(@RequestParam imageFile)` | HTTP POST `/api/ai/recognize-image` | Đọc byte[] của file ảnh upload |
| **3** | `GeminiService.java:82` | `GeminiService` | `recognizeProductImage(imageBytes)` | AIImageController | Mã hóa Base64, dựng cấu trúc `inline_data` |
| **4** | `GeminiService.java:123` | `RestTemplate` | `postForEntity(GEMINI_API_URL, ...)` | GeminiService | Gọi Gemini 2.5 Flash đối chiếu ảnh với danh sách ID |
| **5** | `GeminiService.java:140` | `GeminiService` | Parse chuỗi ID trả về | GeminiService | Bóc tách số ID sản phẩm được nhận diện |
| **6** | `AIImageController.java:48` | `productDetailService` | `getProductDetailById(productId)` | AIImageController | Truy vấn thông tin chi tiết đầy đủ từ Database |
| **7** | `AIChatFragment.kt:193` | `AIChatFragment` | `showAiProductResultDialog(product)` | Nhận HTTP 200 | Hiển thị Dialog kết quả: Tên, ảnh, giá, tồn kho |
| **8** | `AIChatFragment.kt:253` | `AIChatFragment` | `findNavController().navigate(...)` | Bấm "View Product" | Mở `ProductDetailFragment` để mua hàng |

---

## Phần C — Giải thích Code chi tiết theo từng khối lệnh

---

### 1. Kiến trúc RAG (Retrieval-Augmented Generation) trong `GeminiService.java`

Mô hình ngôn ngữ lớn (LLM) thông thường không biết cửa hàng Midori Mart đang có những sản phẩm nào, giá bao nhiêu, và còn bao nhiêu con cá trong bể. Nếu hỏi chay, AI sẽ bị "bịa đặt" (Hallucination).

Dự án áp dụng kỹ thuật **RAG trực tiếp từ Database**:

Tại [`GeminiService.java:32-72`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Service/GeminiService.java#L32-L72):
```java
public String askAI(String userMessage, String language) {
    // 1. RETRIEVAL: Truy vấn danh mục sản phẩm thời gian thực từ Database
    List<productAiEntity> listProducts = repository.getAllProducts();

    // 2. Dựng bảng dữ liệu dạng Text có cấu trúc
    StringBuilder shopData = new StringBuilder();
    for (productAiEntity p : listProducts) {
        String catName = p.getCategoryName() != null ? p.getCategoryName() : "Khác";
        String description = p.getDescription() != null ? p.getDescription() : "Đang cập nhật";
        shopData.append("- Product Name: ").append(p.getName()).append("\n")
                .append("  + Category: ").append(catName).append("\n")
                .append("  + Price: ").append(p.getPrice()).append(" VND\n")
                .append("  + Stock: ").append(p.getQuantity()).append(" items\n")
                .append("  + Description: ").append(description).append("\n\n");
    }

    // 3. Đa ngôn ngữ (Tiếng Việt / Tiếng Anh) dựa trên cài đặt ngôn ngữ của khách
    String langInstruction = "vi".equalsIgnoreCase(language) ? "Hãy trả lời bằng Tiếng Việt." : "Please respond in English.";

    // 4. AUGMENTATION: Ghép dữ liệu kho vào System Prompt với các luật bắt buộc (Grounding Rules)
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

    // 5. GENERATION: Gửi sang Google Gemini 2.5 Flash
    return callGeminiText(systemPrompt);
}
```
- **Tại sao lại chọn model `gemini-2.5-flash`?** Tốc độ phản hồi cực nhanh (dưới 1.5 giây), cửa sổ ngữ cảnh (Context Window) lên đến 1 triệu tokens đủ sức nuốt trọn toàn bộ danh mục hàng nghìn sản phẩm của cửa hàng mà không bị tràn bộ nhớ.

---

### 2. Kỹ thuật Multimodal Vision: Gửi ảnh Camera dạng Base64 qua Google API

Tại [`GeminiService.java:82-137`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Service/GeminiService.java#L82-L137):
```java
public List<Map<String, Object>> recognizeProductImage(byte[] imageBytes) {
    List<productAiEntity> allProducts = repository.getAllProducts();

    // 1. Tạo danh sách ID và Tên sản phẩm để giới hạn không gian tìm kiếm của Gemini
    StringBuilder productList = new StringBuilder();
    for (productAiEntity p : allProducts) {
        productList.append("- ID:").append(p.getId()).append(", Name: ").append(p.getName()).append("\n");
    }

    String prompt = "Look at this image. From the following product list, identify which products appear in or match this image.\n"
            + "Product list:\n" + productList.toString() + "\n"
            + "Return ONLY a comma-separated list of matching product IDs (numbers). If no match, return NONE.";

    // 2. Dựng cấu trúc JSON đa phương thức chuẩn Google Cloud AI:
    // Text part
    Map<String, Object> textPart = new HashMap<>();
    textPart.put("text", prompt);

    // Image part (chuyển byte[] thành chuỗi Base64 đặt trong inline_data)
    Map<String, Object> imageData = new HashMap<>();
    imageData.put("mime_type", "image/jpeg");
    imageData.put("data", Base64.getEncoder().encodeToString(imageBytes));

    Map<String, Object> inlineData = new HashMap<>();
    inlineData.put("inline_data", imageData);

    // Gộp cả 2 phần tử Text và Image vào mảng parts
    Map<String, Object> content = new HashMap<>();
    content.put("parts", new Object[]{textPart, inlineData});

    Map<String, Object> requestBody = new HashMap<>();
    requestBody.put("contents", new Object[]{content});
    // ...
```

#### Phía Backend: Bóc tách ID và lấy chi tiết sản phẩm
Tại [`AIImageController.java:37-55`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/controller/AIImageController.java#L37-L55):
```java
// Gemini trả về chuỗi text ví dụ "12" hoặc "12, 15"
List<Map<String, Object>> matchedProducts = geminiService.recognizeProductImage(imageBytes);

// Backend dùng ID để truy vấn đối tượng productDetailDTO hoàn chỉnh (kèm hình ảnh, giá tiền, mô tả)
List<productDetailDTO> resultList = new ArrayList<>();
for (Map<String, Object> match : matchedProducts) {
    int productId = (Integer) match.get("productId");
    productDetailDTO detail = productDetailService.getProductDetailById(productId);
    if (detail != null) {
        resultList.add(detail);
    }
}
return ResponseEntity.ok(Map.of("success", true, "products", resultList));
```

#### Phía Android: Hiển thị Dialog trực quan và Chuyển hướng mua hàng
Tại [`AIChatFragment.kt:247-257`](file:///d:/DACS%203/Midori/app/src/main/java/com/example/dacs3/ui/chat/AIChatFragment.kt#L247-L257):
```kotlin
btnView.setOnClickListener {
    dialog.dismiss()
    dismiss() // Đóng BottomSheet Chat
    val bundle = Bundle().apply {
        putInt("productId", product.productId)
    }
    // Điều hướng thẳng sang trang Chi tiết sản phẩm với ID được AI nhận diện
    findNavController().navigate(
        R.id.action_AIChatFragment_to_productDetailFragment,
        bundle
    )
}
```

---

## Phần D — Truy vết dữ liệu qua các bước (Data Trace)

### 1. Luồng Text Chat RAG

| Vị trí | Dữ liệu đầu vào | Thao tác xử lý | Dữ liệu đầu ra |
|---|---|---|---|
| **Android Input** | `"Bên mình có bán cá bảy màu không shop?"` | `viewModel.sendMessage()` | JSON `{"message": "...", "language": "vi"}` |
| **Backend DB** | Query `products` và `categories` | Đọc 40 dòng sản phẩm | Danh sách `List<productAiEntity>` |
| **Prompt Injection**| Câu hỏi User + Danh sách 40 sản phẩm | Ghép chuỗi `systemPrompt` | Chuỗi văn bản chứa context và luật nghiêm ngặt |
| **Google Gemini API**| Payload JSON `contents: [{parts: [{text: prompt}]}]` | Model `gemini-2.5-flash` suy luận | `{"candidates": [{"content": {"parts": [{"text": "Dạ chào bạn, Midori Mart hiện có Cá Bảy Màu Dumbo Guppy giá 35.000đ/cặp..."}]}}]}` |
| **Android Adapter** | Nhận chuỗi `reply` | `aiChatAdapter.submitList()` | Hiện bong bóng màu xanh của Bot bên trái |

### 2. Luồng Multimodal Vision

| Vị trí | Dữ liệu đầu vào | Thao tác xử lý | Dữ liệu đầu ra |
|---|---|---|---|
| **Android Camera** | Bitmap chụp thức ăn cá `Tetra Color` | Nén `JPEG, 85`, `ByteArrayOutputStream` | `MultipartBody.Part` tên `image` |
| **Backend Base64** | `imageFile.getBytes()` | `Base64.getEncoder().encodeToString(...)` | Chuỗi Base64 `"/9j/4AAQSkZJRgABAQ..."` |
| **Gemini Vision** | Base64 + Danh sách ID sản phẩm | Đối chiếu đặc trưng thị giác | Chuỗi text `"24"` |
| **Database Detail**| `productId = 24` | `productDetailService.getProductDetailById(24)` | Đối tượng `productDetailDTO` (Tên: Tetra Color, Giá: 85.000đ, Ảnh: tetra.jpg) |
| **Android Dialog** | `productDetailDTO` | Hiện `dialog_ai_product_result` | Hiển thị thẻ card sản phẩm kèm nút "View Product" |

---

## Phần E — Xử lý Database

| Thao tác | Bảng tác động | Câu lệnh SQL thực tế | Mục đích |
|---|---|---|---|
| **Load Tồn kho RAG** | `products`, `categories` | `SELECT p.id, p.name, p.price, p.quantity, p.description, c.name as categoryName FROM products p LEFT JOIN categories c ON p.categoryId = c.id WHERE p.status = 1` | Cung cấp dữ liệu tồn kho sống cho AI |
| **Lấy chi tiết sau Scan**| `products`, `product_images` | `SELECT p.*, (SELECT image_path FROM product_images WHERE product_id = p.id) FROM products p WHERE p.id = ?` | Nạp dữ liệu sản phẩm vừa nhận diện lên UI |

---

## Phần F — Sơ đồ luồng hoạt động Trợ lý AI (Sequence Diagram)

```mermaid
sequenceDiagram
    autonumber
    actor Customer as Khách hàng
    participant UI as AIChatFragment
    participant VM as AIChatViewModel
    participant Controller as AIChatController / AIImageController
    participant Service as GeminiService
    participant DB as MySQL Database
    participant Gemini as Google Gemini 2.5 Flash API

    alt Luồng 1: Chatbot Tư vấn Bán hàng RAG
        Customer->>UI: Nhập "Shop có loại thức ăn cá nào?"
        UI->>VM: sendMessage(msg)
        VM->>Controller: POST /api/ai-chat/ask
        Controller->>Service: askAI(msg, "vi")
        Service->>DB: SELECT * FROM products WHERE status = 1
        DB-->>Service: Danh sách sản phẩm thực tế
        Service->>Service: Ghép System Prompt chứa dữ liệu kho & chống ảo giác
        Service->>Gemini: POST /v1beta/models/gemini-2.5-flash:generateContent
        Gemini-->>Service: "Dạ Midori Mart có thức ăn Tetra Bits (65k) và Cám Mizuho (45k)..."
        Service-->>Controller: Chuỗi trả lời
        Controller-->>VM: HTTP 200 {"reply": "..."}
        VM-->>UI: Cập nhật RecyclerView tin nhắn
    else Luồng 2: Nhận diện Sản phẩm qua Camera Vision
        Customer->>UI: Bấm nút Camera -> Chụp ảnh bao cám cá
        UI->>Controller: POST /api/ai/recognize-image (Multipart file)
        Controller->>Service: recognizeProductImage(imageBytes)
        Service->>DB: Lấy danh sách ID và Name
        DB-->>Service: List ID & Name
        Service->>Service: Encode Base64 ảnh vào inline_data
        Service->>Gemini: POST /models/gemini-2.5-flash:generateContent (Text + Image)
        Gemini-->>Service: Text trả về: "24"
        Service-->>Controller: Matched productId = 24
        Controller->>DB: getProductDetailById(24)
        DB-->>Controller: Chi tiết sản phẩm #24
        Controller-->>UI: HTTP 200 {"success": true, "products": [productDetailDTO]}
        UI->>Customer: Hiện Dialog xem nhanh sản phẩm kèm nút "View Product"
        Customer->>UI: Bấm "View Product" -> Chuyển thẳng sang ProductDetailFragment!
    end
```

---

## Phần G — Nhánh lỗi và trường hợp ngoại lệ

| Trường hợp lỗi | Điều kiện kích hoạt | Vị trí xử lý trong mã nguồn | Hành vi chương trình |
|---|---|---|---|
| **Gemini hết quota hoặc lỗi mạng** | Quá hạn mức request hoặc mất internet Backend | `GeminiService.java:202-205` | Khối `catch` trả về: `"Sorry, AI system is under maintenance. Please try again later!"` |
| **Ảnh chụp không nhận diện được món nào** | Chụp hình mặt bàn, sàn nhà hoặc đồ vật không bán trong shop | `GeminiService.java:137` | Gemini trả lời `"NONE"`. Android hiện thông báo Toast: `getString(R.string.msg_no_product_found)` |
| **Sản phẩm hết hàng (Stock = 0)** | Khách hỏi mua món có `quantity = 0` | Quy tắc số 2 trong `GeminiService.java:61` | AI tuân thủ luật System Prompt: Báo rõ hết hàng và gợi ý dòng sản phẩm tương tự đang còn hàng |
| **Gửi tin nhắn rỗng** | Ô nhập văn bản để trắng | `AIChatFragment.kt:128` | Điều kiện `if (msg.isNotEmpty())` chặn không gửi |

---

## Phần H — Tóm tắt cách tự lần code và câu hỏi phản biện

### 1. Vị trí đặt Breakpoint khi kiểm tra AI
1. **Điểm dừng 1 (Bơm dữ liệu RAG):** Đặt breakpoint tại [`GeminiService.java:55`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Service/GeminiService.java#L55). Quan sát biến `systemPrompt` để thấy toàn bộ danh mục sản phẩm từ Database được chèn vào prompt như thế nào.
2. **Điểm dừng 2 (Multimodal Base64 Image):** Đặt breakpoint tại [`GeminiService.java:102`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Service/GeminiService.java#L102). Quan sát chuỗi Base64 được tạo ra từ ảnh chụp của camera điện thoại.
3. **Điểm dừng 3 (Bóc tách ID):** Đặt breakpoint tại [`GeminiService.java:140`](file:///d:/DACS%203/Backend_Midori/src/main/java/com/example/BEMidori/Service/GeminiService.java#L140) để xem chuỗi ID mà Gemini trích xuất được từ hình ảnh.

### 2. Câu hỏi phản biện đồ án thường gặp
- **Hỏi:** *"Làm sao đảm bảo Chatbot AI không tư vấn sai giá hoặc giới thiệu các sản phẩm mà cửa hàng không hề có?"*
  - **Trả lời:** Em sử dụng kiến trúc RAG (Retrieval-Augmented Generation). Khi nhận câu hỏi của khách, Backend truy vấn bảng `products` trong MySQL để lấy chính xác tên, giá và số lượng tồn kho thực tế. Dữ liệu này được nhúng trực tiếp vào System Prompt kèm theo các điều luật nghiêm ngặt: *"NEVER make up products, prices, or benefits not in the list"* và *"If stock = 0, inform customer it's out of stock"*. Nhờ đó, AI bị khóa ngữ cảnh vào cơ sở dữ liệu của shop và không thể bịa đặt.
- **Hỏi:** *"Tính năng tìm kiếm bằng hình ảnh hoạt động như thế nào?"*
  - **Trả lời:** Ứng dụng tận dụng khả năng nhận diện đa phương thức (Multimodal Vision) của mô hình `gemini-2.5-flash`. Ảnh chụp từ camera được nén JPEG và mã hóa Base64 gửi trong trường `inline_data` cùng danh sách ID sản phẩm. Gemini sẽ phân tích hình ảnh và trả về danh sách ID phù hợp nhất. Backend lấy ID đó truy vấn chi tiết từ Database và trả về cho Android hiển thị Dialog mua hàng ngay lập tức.
