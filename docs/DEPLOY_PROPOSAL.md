# Đề xuất Kiến trúc Triển khai Hệ thống hiện tại

## 1. Tổng quan Giải pháp Hiện tại

Mục tiêu của hệ thống trong giai đoạn đầu là **triển khai nhanh, vận hành gọn và tối ưu chi phí** khi lưu lượng truy cập còn thấp. Kiến trúc được chia làm hai phần:

* **Backend — AWS EC2 + S3 + SSM + ngrok:**
  * **Tự động hóa CI/CD:** Khi push code lên nhánh `main`, GitHub Actions tự build file `app.jar` và đẩy lên S3. Sau đó, AWS Systems Manager tự động ra lệnh cho EC2 kéo file mới về và khởi động lại dịch vụ mà không cần mở cổng SSH.
  * **Tự động phục hồi:** Dịch vụ chạy ngầm qua `systemd` trên Linux. Mỗi khi bật lại EC2, server tự động khởi chạy mà không cần thao tác tay.
  * **Cấp HTTPS tức thì:** Sử dụng `ngrok` tạo đường hầm kết nối với tên miền tĩnh có sẵn HTTPS. Cách này giúp Frontend gọi API mượt mà, tránh lỗi chặn kết nối không bảo mật từ trình duyệt mà không cần mua tên miền.

* **Frontend — Vercel:**
  * Kết nối trực tiếp với GitHub để tự động build và deploy mỗi khi có code mới.
  * Tận dụng sẵn mạng phân phối nội dung toàn cầu và chứng chỉ SSL miễn phí của Vercel, đáp ứng tốt lượng truy cập giai đoạn đầu.

---

## 2. So sánh với Phương án Phổ biến & Lý do Lựa chọn

### Backend: Chạy trực tiếp file JAR qua S3 & SSM vs. Đóng gói Docker

Cả hai cách đều có thể tự động hóa hoàn toàn bằng GitHub Actions và SSM, nhưng khác nhau về bản chất đóng gói và mức độ sử dụng tài nguyên:

| Tiêu chí | Chạy trực tiếp file JAR | Chạy bằng Docker |
| :--- | :--- | :--- |
| **Tài nguyên máy chủ** | JVM chạy trực tiếp trên hệ điều hành chủ, dành toàn bộ RAM và CPU cho ứng dụng Java. | Tốn thêm một phần RAM và CPU cho Docker Engine cùng lớp ảo hóa mạng. |
| **Kích thước & Tốc độ truyền tải** | Chỉ build và tải duy nhất file `app.jar` nhẹ vài chục MB qua mạng nội bộ AWS. | Đóng gói cả hệ điều hành nền cùng môi trường Java thành image nặng hàng trăm MB, tốn thời gian push/pull qua registry. |
| **Quản lý môi trường** | Cần cài sẵn đúng phiên bản Java 21 trên EC2 một lần duy nhất, sau đó chỉ việc thay thế file JAR. | Đóng gói trọn vẹn môi trường bên trong container, chạy đồng nhất trên mọi máy chủ mà không cần cài đặt trước. |
| **Khả năng cô lập** | Phù hợp chạy một ứng dụng đơn lẻ trên một máy chủ. | Dễ dàng chạy nhiều dịch vụ khác nhau trên cùng một máy mà không xung đột thư viện, hoặc nhân bản thành nhiều bản sao khi cần. |

**Lý do chọn:** Dự án hiện tại chỉ có một dịch vụ Backend duy nhất chạy trên một EC2 cấu hình nhỏ. Bản thân file JAR của Spring Boot đã gói gọn toàn bộ thư viện bên trong nên việc bọc thêm Docker là chưa cần thiết. Chạy trực tiếp file JAR giúp tiết kiệm tối đa RAM trên máy chủ nhỏ và rút ngắn thời gian cập nhật code. Kết hợp cùng `ngrok`, hệ thống có ngay đường truyền HTTPS với chi phí bằng 0.

---

### Frontend: Vercel vs. AWS S3 + CloudFront

Cả hai cách đều phục vụ tốt một Frontend tĩnh với HTTPS miễn phí (S3 + CloudFront dùng tên miền mặc định `*.cloudfront.net`). Điểm khác nhau nằm ở công sức thiết lập ban đầu và trải nghiệm phát triển hàng ngày:

| Tiêu chí | Vercel | AWS S3 + CloudFront |
| :--- | :--- | :--- |
| **Quy trình CI/CD** | Tích hợp sẵn khi kết nối GitHub, không cần viết kịch bản triển khai. | Cần viết một workflow GitHub Actions để build, đồng bộ file lên S3 và xóa cache CloudFront. Công việc làm một lần, tương tự pipeline Backend. |
| **Cấu hình ban đầu** | Gần như không có, nhận diện framework và tự build. | Cần cấu hình Origin Access Control cho bucket, Default root object, và custom error response để xử lý route của SPA. |
| **Môi trường xem trước** | Tự tạo link riêng cho từng nhánh hoặc Pull Request. | Không có sẵn, muốn có phải tự dựng thêm. |
| **Khôi phục phiên bản** | Quay lại bản deploy cũ bằng một thao tác trên giao diện. | Phải deploy lại bản cũ hoặc tự quản lý phiên bản file trên S3. |
| **Quản lý hạ tầng** | Nằm tách biệt khỏi AWS, cần thêm một tài khoản và một nơi quản lý biến môi trường. | Nằm chung tài khoản AWS với Backend, quản lý và theo dõi chi phí tập trung. |
| **Chi phí và điều khoản** | Gói miễn phí đủ cho giai đoạn đầu. Cần đối chiếu điều khoản với mục đích sử dụng, vì gói này có thể giới hạn cho dự án phi thương mại. | Gần như miễn phí nhờ Free Tier, nhưng cần theo dõi lượng request và băng thông khi lưu lượng tăng. |

**Lý do chọn:** Mục tiêu hiện tại là đưa MVP lên chạy nhanh. Vercel loại bỏ phần cấu hình hạ tầng và pipeline cho Frontend, đồng thời cung cấp link xem trước theo từng Pull Request để kiểm thử tính năng trước khi merge. Những nhược điểm của Vercel gồm việc nằm ngoài tài khoản AWS và cần theo dõi điều khoản gói miễn phí, chưa gây ảnh hưởng ở quy mô một dự án nhỏ với một Frontend duy nhất. Lợi ích về tốc độ triển khai và vòng lặp kiểm thử lớn hơn các chi phí này. Nếu sau này cần gom toàn bộ hạ tầng về một nơi hoặc chi phí tăng, Frontend tĩnh có thể chuyển sang S3 + CloudFront bằng một workflow GitHub Actions mà không cần sửa mã nguồn.

---

## 3. Hướng mở rộng sau này

Kiến trúc hiện tại hoàn toàn phù hợp cho giai đoạn khởi đầu. Khi sản phẩm có lượng người dùng lớn hơn, hệ thống có thể nâng cấp mượt mà mà không cần sửa code:

1. **Thay `ngrok` bằng Tên miền chính thức:** Khi lượng truy cập vượt giới hạn gói miễn phí của `ngrok`, hệ thống sẽ chuyển sang dùng tên miền riêng kết hợp Nginx hoặc dịch vụ quản lý SSL của AWS để đảm bảo băng thông không giới hạn.
2. **Đóng gói Docker lên AWS ECS:** Khi cần chạy nhiều bản sao ứng dụng cùng lúc để chịu tải cao, file `app.jar` hiện tại có thể đóng gói vào Docker và đưa lên ECS một cách dễ dàng.
3. **Chuyển Frontend về AWS:** Khi cần gom hạ tầng về một tài khoản hoặc kiểm soát chi phí tốt hơn, Frontend tĩnh có thể chuyển sang S3 + CloudFront cùng tên miền riêng và chứng chỉ ACM mà không cần sửa mã nguồn.