# Kịch bản demo 3 phút

Quay một mạch, mục tiêu **2:50** để chừa thời gian cho tải trang và phản hồi AI. Bắt đầu từ tài khoản demo vừa nạp lại, ngày ứng dụng **02/12/2026**. Các khoản thu chi được tạo khi tua ngày chỉ dành cho tài khoản demo; hóa đơn và mặt hàng vẫn phải được người dùng nhập hoặc quét.

## Chuẩn bị và chạy thử

1. Mở bản sẽ quay, kiểm tra backend và Gemini hoạt động. Đặt sẵn ảnh `docs/samples/receipts/Supermarket&Convenient_Store/synthetic_coopmart_persona_linh.jpg` và tên `Kem chống nắng La Roche-Posay Anthelios 50ml` để dán nhanh.
2. **Chạy thử theo đúng thứ tự quay:** vào tài khoản demo → đọc **và lưu** hóa đơn → mở Tủ đồ và Kế hoạch tiết kiệm → Kiểm tra trước khi mua với giá `450000`, danh mục **Mỹ phẩm & skincare** → nhập khoản chi 10 triệu → bấm `+30 ngày`. Ghi lại nhãn, số tiền và thời gian phản hồi thực tế trên bản sẽ quay.
3. Bấm **Nạp lại dữ liệu mẫu**, rồi đăng xuất để quay lại màn hình đầu. Chạy lại trên **cùng tiến trình backend** nếu muốn tận dụng cache AI. Cache phụ thuộc chính xác vào dữ liệu đầu vào; kết quả quét hóa đơn hoặc dữ liệu thay đổi có thể làm cache không khớp. **Không hứa phản hồi 0 ms hay chắc chắn có nhãn “Lời khuyên do AI viết”.** Nếu AI không sẵn sàng, ứng dụng có lời khuyên mẫu; lời thoại chỉ nói “ứng dụng gợi ý”.
4. Kiểm tra số trong bảng dưới với bản chạy thử. Nếu khác, đọc số đang hiện trên màn hình; không đọc một con số cũ thuộc trạng thái dữ liệu khác.

## Kịch bản quay

| Thời gian | Thao tác | Điều cần chỉ trên màn hình | Lời thoại gợi ý |
|---|---|---|---|
| **0:00–0:20** | Bấm **Vào tài khoản demo**, mở Tổng quan. | Số dư, hai món sắp hết, tiền nhà sắp đến hạn và mục tiêu 30 triệu. | “Linh có thu nhập đều nhưng nhiều món đồ dùng sẽ hết gần nhau. Tổng quan cho thấy cả khoản phải trả và các món sắp hết, để Linh biết trước lúc nào cần tiền.” |
| **0:20–0:55** | Vào **Thêm giao dịch → Ảnh hóa đơn**, chọn ảnh Co.opmart, bấm **Đọc hóa đơn**, kiểm tra các dòng rồi **Lưu**. | Ảnh mẫu dự kiến có 6 món, tổng 493.000đ; chỉ món dầu gội được nối với món trong tủ và chu kỳ mới sau khi lưu. | “Linh chụp hóa đơn siêu thị. Ứng dụng đọc từng món, nhận ra dầu gội đã có trong tủ và cập nhật chu kỳ sử dụng từ lần mua mới.” |
| **0:55–1:30** | Mở **Tủ đồ**, chọn nước hoa; sang **Kế hoạch tiết kiệm**, chọn tháng **02/2027**. | Ngày dự kiến hết của nước hoa và cột tháng 2 thấp hơn các tháng nhẹ hơn; xem tiền mua lại được dự phóng. | “Kế hoạch 30 triệu được chia theo từng tháng. Hệ thống dự báo nhiều món đến kỳ mua lại vào tháng 2, nên dự tính để dành ít hơn trong tháng này. Chi tái mua ở đây là dự báo, chưa phải giao dịch đã phát sinh.” |
| **1:30–2:05** | Vào **Kiểm tra trước khi mua**; dán tên kem chống nắng, nhập **450000**, chọn **Mỹ phẩm & skincare**, bấm **Kiểm tra**, rồi **Để sau**. | Cảnh báo trùng món, ngày dùng còn lại, tác động lên kế hoạch và lời khuyên đang hiển thị. | “Trước khi mua thêm kem chống nắng, Linh kiểm tra. Ứng dụng thấy món đang dùng vẫn còn, tính tác động đến mục tiêu và gợi ý để sau. Linh chưa ghi khoản chi này.” |
| **2:05–2:50** | Sang **Thu chi**, nhập **một khoản chi 10.000.000đ**, danh mục **Mua sắm**, mô tả `Sắm đồ lễ cuối năm`. Bấm **+30 ngày**, mở Thông báo rồi Kế hoạch tiết kiệm. **Không nhập lương bằng tay.** | Thanh tua ngày báo giao dịch mẫu vừa tạo; tháng 12 được chốt, lịch sử tái cân bằng và tiến độ mục tiêu đổi theo thu chi thực tế. | “Nếu Linh phát sinh khoản mua sắm 10 triệu, kế hoạch phải phản ứng với khoản chi này. Tua sang đầu tháng 1, tài khoản demo điền lương, khoản cố định và chi tiêu thường ngày. Hệ thống tính tiền thực để dành từ các giao dịch đã ghi, chốt tháng 12 rồi cân bằng lại kế hoạch.” |

## Kiểm tra số liệu trước khi quay

- **Cảnh 1–4:** ảnh hóa đơn ghi ngày **29/11/2026**, nên khoản 493.000đ khi lưu ảnh hưởng số dư và dữ liệu tháng 11, không phải chi tháng 12. Các số sau khi quét có thể phụ thuộc vào bản review được xác nhận; dùng đúng số màn hình vừa tạo.
- **Cảnh 5:** chỉ nhập **10 triệu chi**. Khi tua từ **02/12/2026** thêm 30 ngày, ngày ứng dụng là **01/01/2027**. Bộ tạo dữ liệu demo tự thêm lương còn thiếu, khoản cố định đến hạn và chi hằng ngày; lương tháng 12 không cần nhập lại. Theo mẫu hiện tại, trước khoản mua sắm thêm, tháng 12 để dành khoảng **8,13 triệu**; thêm 10 triệu chi khiến tiền thực để dành của tháng 12 được kẹp ở **0đ**. Xác nhận con số và các phiên bản kế hoạch trên bản chạy thật trước khi đọc thành lời.
- **Nếu tua tiếp các tháng:** ngày hết và chi tái mua vẫn là **dự báo**; ứng dụng không tự ghi khoản mua lại đồ dùng. Tiền thực để dành mỗi tháng được tính từ khoản thu trừ khoản chi đã ghi (tối thiểu 0đ). Vì các lần mua dự báo chưa phát sinh thành giao dịch, Linh có thể đạt mục tiêu sớm hơn lịch dự kiến. Khi thuyết minh, đọc tiến độ đang hiện trên màn hình và nói rõ lý do này; không khẳng định kế hoạch ban đầu đã dự đoán đúng ngày về đích thực tế.
- Không dùng lại các mốc **5 triệu đã để dành**, **17% tiến độ**, số tiền gợi ý cắt giảm hay thứ tự phiên bản từ kịch bản cũ. Chúng được tính khi **chưa** có dữ liệu tự tạo qua ngày.
- **Về ngày gốc** chỉ đưa đồng hồ về 02/12, vẫn giữ giao dịch đã tạo. Để quay lại từ đầu, bấm **Nạp lại dữ liệu mẫu**.

Nếu phản hồi AI hoặc thao tác chậm, quay từng đoạn rồi ghép; kiểm tra file MP4 cuối cùng **dưới 3:00**.
