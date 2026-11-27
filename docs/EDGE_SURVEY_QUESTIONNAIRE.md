# Bảng Câu Hỏi Khảo Sát Các Đoạn Đường (Edges) — Giai Đoạn 3A

**Dự án:** VoiceNavigator — Bản đồ điều hướng giọng nói Cơ sở 1 (227 Nguyễn Văn Cừ, Quận 5)  
**Ngày lập:** 2026-11-26  
**Dữ liệu tham chiếu:** `data/surveyed/campus.surveyed.json` (18 điểm nút `N01`–`N18`, 25 cạnh có hướng `E01`–`E25`, 9 điểm POI)  
**Mục đích:** Thu thập xác nhận từ nhóm khảo sát để:
1. Mở khóa các tuyến đường đang bị chặn ở trạng thái `NEEDS_SURVEY` (hiện mới có **4 / 72** cặp POI định tuyến được).
2. Xác định các đoạn đường nào đi được **chiều ngược lại** và cần câu chỉ dẫn riêng cho chiều ngược.
3. Chuẩn hóa mốc nhận diện bằng gậy dò đường, thao tác rẽ, chướng ngại vật (bậc thềm, gờ vỉa hè, xe máy) và giải quyết các mâu thuẫn ghi chép từ lần nhập liệu Excel đầu tiên.

---

## 1. Các Quyết Định Đã Chốt (Không Hỏi Lại)

Các nội dung dưới đây **đã được chủ dự án xác nhận chính thức** và được giữ cố định làm nền tảng:
- **`N01` và `N02`:** `N01` là Cổng phụ trái (phía Tòa I, nối `N03`); `N02` là Cổng phụ phải (phía Giảng đường 1, nối `N05`). Nhãn `N01`/`N02` dưới chân hình vẽ tay bị ghi đảo.
- **Dòng mẫu Excel & Cổng chính:** 3 dòng đầu trong các sheet Excel (`IMG_0001`–`IMG_0003`) là dữ liệu mẫu; Cổng chính nằm ngoài phạm vi đồ thị hiện tại.
- **`N05` và `N06`:** Là 2 vị trí vật lý tách biệt (`N05` vỉa hè cổng phụ phải; `N06` đầu bồn cây Giảng đường 1).
- **`N08` và `N09`:** `N08` là góc bồn cây Tòa I bên tay trái; `N09` là góc bồn cây Giảng đường 1 bên tay phải (dòng trùng `N09` thứ hai trong Excel đã gộp chứng cứ vào `E10`).
- **`N13`:** Thuộc **Tòa A** (Lối vào hành lang Tòa A); hàng cột chắn inox bên phải là mốc dò gậy, không phải node riêng.
- **`N07` (Cột cờ):** Chỉ kết nối hai chiều với `N10` (`E21`, `E22`) và `N13` (`E23`, `E24`). Hai đường chéo cũ `E19` (`N08→N07`) và `E20` (`N09→N07`) **đã loại bỏ vĩnh viễn (`REJECTED`)** vì băng chéo sân trống không có điểm tựa gậy an toàn.
- **`N17` và `N18`:** `N17` là khe hở giữa hai đoạn bồn cây trên nhánh trái `N06–N09` (điểm trung gian, không phải POI); từ `N17` có nhánh ngang `E25` dẫn vào `N18` (cửa chính Giảng đường 1 — POI).
- **Danh sách 9 POI hiện tại:** `N01`, `N02`, `N10` (trước Tòa B), `N11` (cửa Tòa I), `N12` (sảnh Tòa C), `N13` (hành lang Tòa A), `N14` (giao B–F), `N16` (giao C–F), `N18` (cửa Giảng đường 1).

---

## 2. Phân Biệt Hai Mức Độ Xác Nhận

Khi trả lời từng câu hỏi bên dưới, mong nhóm khảo sát tách biệt rõ hai khía cạnh:
1. **Xác nhận kết nối vật lý (Physical Connectivity):** Lối đi có tồn tại thực tế, thông suốt, không bị rào chắn/khóa cửa hay không? Đi ngược lại được không? *(Thường nhóm có thể trả lời ngay từ trí nhớ thực tế tại trường.)*
2. **Kiểm chứng an toàn tiếp cận cho người khiếm thị (Accessibility & Safety Verification):** Có gờ vỉa hè/tường/bồn cây liên tục hoặc ngắt quãng để dò bằng gậy trắng không? Có bậc tam cấp, dốc, nắp cống hở, hay luồng xe máy cắt ngang nguy hiểm không? Câu chỉ dẫn trái/phải theo từng chiều cụ thể là gì? *(Nếu chưa chắc chắn về chi tiết bậc thềm/gờ dẫn hướng, vui lòng đánh dấu "Cần kiểm tra thực địa".)*

---

## 3. Bảng Đối Chiếu Toàn Bộ 25 Cạnh Hiện Có (`E01`–`E25`)

| Mã cạnh | Chiều hiện tại | Trạng thái hiện tại | Khu vực | Câu hỏi kiểm tra |
|---|---|---|---|---|
| `E01` | `N01 → N03` | `READY` | Khu vực 3 — Trục Tây (Cổng phụ trái – Tòa I – Tòa C) | **EQ-06** |
| `E02` | `N03 → N04` | `READY` *(xung đột hồ sơ gốc)* | Khu vực 3 — Trục Tây | **EQ-06** |
| `E03` | `N02 → N05` | `READY` | Khu vực 4 — Trục Đông (Cổng phụ phải – GĐ1 – Tòa A) | **EQ-08** |
| `E04` | `N05 → N06` | `READY` *(xung đột hồ sơ gốc)* | Khu vực 4 — Trục Đông | **EQ-08** |
| `E05` | `N04 → N08` (đường ngoài) | `READY` | Khu vực 3 — Trục Tây | **EQ-07** |
| `E06` | `N04 → N08` (vỉa hè) | `READY` *(xung đột hồ sơ gốc)* | Khu vực 3 — Trục Tây | **EQ-07** |
| `E07` | `N17 → N09` (nửa sau nhánh trái GĐ1) | `NEEDS_SURVEY` | Khu vực 4 — Trục Đông | **EQ-09** |
| `E08` | `N06 → N09` (nhánh phải sát tường GĐ1) | `READY` *(xung đột hồ sơ gốc)* | Khu vực 4 — Trục Đông | **EQ-08** |
| `E09` | `N08 → N10` | `NEEDS_SURVEY` | Khu vực 2 — Sân trung tâm & Cột cờ | **EQ-04** |
| `E10` | `N09 → N13` | `READY` | Khu vực 4 — Trục Đông | **EQ-10** |
| `E11` | `N10 → N14` (hành lang Tòa B) | `NEEDS_SURVEY` | Khu vực 1 — Hành lang phía Bắc (Tòa C – F – B – E) | **EQ-02** |
| `E12` | `N10 → N14` (đường ngoài rẽ trái) | `NEEDS_SURVEY` | Khu vực 1 — Hành lang phía Bắc | **EQ-02** |
| `E13` | `N08 → N11` | `READY` | Khu vực 3 — Trục Tây | **EQ-07** |
| `E14` | `N11 → N12` | `READY` | Khu vực 3 — Trục Tây | **EQ-07** |
| `E15` | `N12 → N16` | `NEEDS_SURVEY` | Khu vực 1 — Hành lang phía Bắc | **EQ-01** |
| `E16` | `N16 → N14` | `NEEDS_SURVEY` | Khu vực 1 — Hành lang phía Bắc | **EQ-01** |
| `E17` | `N14 → N15` | `REJECTED` | Khu vực 1 — Hành lang phía Bắc | **EQ-03** |
| `E18` | `N06 → N17` (nửa đầu nhánh trái GĐ1) | `NEEDS_SURVEY` | Khu vực 4 — Trục Đông | **EQ-09** |
| `E19` | `N08 → N07` | `REJECTED` *(đã chốt loại bỏ)* | Khu vực 2 — Sân trung tâm & Cột cờ | **EQ-05** *(chỉ đối chiếu ranh giới)* |
| `E20` | `N09 → N07` | `REJECTED` *(đã chốt loại bỏ)* | Khu vực 2 — Sân trung tâm & Cột cờ | **EQ-05** *(chỉ đối chiếu ranh giới)* |
| `E21` | `N07 → N10` | `NEEDS_SURVEY` | Khu vực 2 — Sân trung tâm & Cột cờ | **EQ-05** |
| `E22` | `N10 → N07` | `NEEDS_SURVEY` | Khu vực 2 — Sân trung tâm & Cột cờ | **EQ-05** |
| `E23` | `N07 → N13` | `NEEDS_SURVEY` | Khu vực 2 — Sân trung tâm & Cột cờ | **EQ-05** |
| `E24` | `N13 → N07` | `NEEDS_SURVEY` | Khu vực 2 — Sân trung tâm & Cột cờ | **EQ-05** |
| `E25` | `N17 → N18` (nhánh ngang vào cửa GĐ1) | `NEEDS_SURVEY` | Khu vực 4 — Trục Đông | **EQ-09** |

---

## Khu Vực 1: Hành Lang Phía Bắc — Tòa C, Tòa F, Tòa B, Tòa E (Ưu Tiên P0 — Mở Khóa Nhiều Tuyến Nhất)

### EQ-01 (Ưu tiên P0 — Mở khóa ngay +7 tuyến đi xuôi và các tuyến chiều ngược khu Bắc)
- **Node / Cạnh liên quan:** `N12`, `N16`, `N14` | **`E15` (`N12 → N16`), `E16` (`N16 → N14`)** *(Nhánh B08)*.
- **Cách hiểu hiện tại:**
  - `E15` (`NEEDS_SURVEY`): Từ sảnh lối vào Tòa C (`N12`, nơi có bậc thang sảnh Tòa C phía trước) đi vào hành lang trong nhà Tòa C (tường bên trái, sàn gạch men) thẳng tới giao điểm Tòa C – F (`N16`, nhận biết bằng hai cột trụ bê tông hai bên).
  - `E16` (`NEEDS_SURVEY`): Từ `N16` đi thẳng dọc hành lang Tòa F (tường bên trái, qua đoạn dốc bê tông nhám màu đỏ ở khu Sinh học) tới giao điểm Tòa B – F (`N14`).
- **Điểm chưa chắc chắn / mâu thuẫn cần làm rõ:**
  1. Tại đầu `N12` bước vào `E15`: người đi từ sân `N11 → N12` phải bước lên **mấy bậc thang** tại sảnh Tòa C, hay có lối dốc đi kèm?
  2. Giữa `N16` và `N14` (`E16`): trong sheet `Photos` dòng 35, ảnh `18.cạnh` được gán cho `N16_N14` nhưng ghi chú lại viết *"Đường đi từ mốc tòa B và F sang mốc tòa C và F"* (chiều ngược `N14 → N16`); đồng thời thiếu file `14a.cạnh` trên ổ đĩa.
  3. Chưa có cạnh chiều ngược `N14 → N16` và `N16 → N12`.
- **Câu hỏi cho nhóm khảo sát:**
  1. *(Kết nối vật lý & 2 chiều)* Hành lang `N12 ↔ N16 ↔ N14` có thông suốt và mở cửa thường xuyên trong giờ học để đi cả hai chiều (`N12 → N16 → N14` và `N14 → N16 → N12`) không? Tại `N16` từ hành lang Tòa C chuyển sang hành lang Tòa F là **đi thẳng** hay phải **rẽ trái / rẽ phải**?
  2. *(An toàn tiếp cận & mốc gậy dò)*
     - Tại `N12` vào `E15`: có bao nhiêu bậc thềm, chiều cao ước lượng bao nhiêu, có tay vịn không?
     - Trên `E15` và `E16`: người dùng gậy trắng có thể dò liên tục dọc bức tường bên nào (trái hay phải theo từng chiều)? Đoạn dốc nhám đỏ trên `E16` có gờ thành hai bên hay bằng phẳng sát tường?
     - Khi đi chiều ngược `N14 → N16` và `N16 → N12`: hướng rẽ tại `N16` là rẽ hướng nào, và tường dẫn hướng nằm bên tay nào?
- **Phương thức xác minh dự kiến:** `[ ]` Đủ thông tin trả lời trực tiếp từ kiến thức thực tế của nhóm / `[ ]` Cần kiểm tra thực địa bổ sung (nhất là số bậc tại `N12` và hướng rẽ tại `N16`).
- **Phần trả lời của nhóm khảo sát:**
  - *Kết nối & hướng rẽ tại `N16` (xuôi / ngược):* ....................................................................................................
  - *Bậc thềm tại `N12` & đoạn dốc trên `E16`:* ....................................................................................................
  - *Mốc tường/cột dẫn hướng chiều xuôi (`N12→N16→N14`):* ....................................................................................
  - *Mốc tường/cột dẫn hướng chiều ngược (`N14→N16→N12`):* ..................................................................................
  - *Đánh giá đủ điều kiện an toàn cho người khiếm thị chưa:* .................................................................................

---

### EQ-02 (Ưu tiên P0 — Chính sách chọn tuyến song song qua Tòa B & chiều ngược)
- **Node / Cạnh liên quan:** `N10`, `N14` | **`E11` (`N10 → N14` hành lang Tòa B), `E12` (`N10 → N14` đường nhựa ngoài trời)** *(Nhánh B06 & B07)*.
- **Cách hiểu hiện tại:**
  - `E11` (`NEEDS_SURVEY`, `enter_door`, `corridor_wall`): Từ `N10` vòng qua chậu cây, bước lên hành lang Tòa B (cao hơn mặt đường), đi thẳng trong hành lang Tòa B tới `N14`; có bậc cao `~15cm` gần khu vực ATM.
  - `E12` (`NEEDS_SURVEY`, `bear_left`, `sidewalk_curb`): Từ `N10` đi đường nhựa phẳng ngoài trời dọc theo hành lang Tòa B, gần cuối Tòa B thì **rẽ trái** vào hành lang để đến `N14` (tránh bậc thềm trong nhà, nhưng đi chung mặt đường nhựa ngoài trời).
- **Điểm chưa chắc chắn / mâu thuẫn cần làm rõ:**
  1. Nếu cả `E11` và `E12` cùng khả dụng, hệ thống cần quyết định rõ **tuyến nào an toàn hơn cho người khiếm thị dùng gậy trắng** (trong nhà `E11` có tường dẫn hướng liên tục nhưng vướng bậc bước lên và bậc `~15cm` chỗ ATM; ngoài trời `E12` phẳng hơn nhưng có xe máy/ô tô lưu thông và cần mốc nhận biết chính xác chỗ rẽ trái vào hành lang).
  2. Chưa rõ cả hai lối này có đi ngược từ `N14 → N10` an toàn được không.
- **Câu hỏi cho nhóm khảo sát:**
  1. *(Kết nối & lựa chọn ưu tiên)* Giữa **hành lang trong nhà `E11`** và **đường ngoài trời `E12`**, lối nào nhóm khảo sát khuyến nghị dùng làm **tuyến chính ưu tiên cho người khiếm thị dùng gậy**? Lối còn lại nên giữ làm tuyến dự phòng hay không khuyến khích đi?
  2. *(Chi tiết dẫn hướng trên `E11`)* Khi bước từ mặt sân `N10` lên hành lang Tòa B và tại bậc `~15cm` khu vực ATM: mỗi chỗ có đúng 1 bậc hay nhiều bậc? Tường/cột bên trái có liên tục để dò gậy suốt từ `N10` tới `N14` không?
  3. *(Chi tiết dẫn hướng trên `E12`)* Trên đường nhựa ngoài trời dọc Tòa B, người khiếm thị dựa gậy vào mép thềm hành lang bên trái hay gờ vỉa hè nào? **Dấu hiệu tiếp xúc cụ thể nào** báo hiệu đúng vị trí cần **rẽ trái** bước vào hành lang để tới `N14` (ví dụ: hết dãy bồn cây, khe mở bậc thềm, cột tròn...)? Có bậc gờ khi rẽ trái vào không?
  4. *(Chiều ngược `N14 → N10`)* Đi ngược từ `N14` về `N10` có thực hiện được dễ dàng không? Nếu đi trong hành lang (`E11` ngược) thì bậc `~15cm` thành **bước xuống** có nguy cơ hụt chân không, và khi ra khỏi hành lang gặp chậu cây trước `N10` thì xử lý thế nào?
- **Phương thức xác minh dự kiến:** `[ ]` Trả lời trực tiếp từ kiến thức của nhóm / `[ ]` Cần kiểm tra thực địa điểm rẽ trái của `E12` và bậc ATM của `E11`.
- **Phần trả lời của nhóm khảo sát:**
  - *Tuyến ưu tiên cho người khiếm thị (`E11` hay `E12`) và lý do:* ........................................................................
  - *Chi tiết bậc thềm & tường dẫn hướng của `E11`:* ..........................................................................................
  - *Mốc dò gậy & dấu hiệu điểm rẽ trái trên `E12` (+ mức độ xe cộ):* ...................................................................
  - *Khả năng & chỉ dẫn chiều ngược `N14 → N10`:* .............................................................................................

---

### EQ-03 (Ưu tiên P2 — Làm rõ mâu thuẫn cầu thang tại `N14 → N15`)
- **Node / Cạnh liên quan:** `N14`, `N15` | **`E17` (`N14 → N15`)** *(Nhánh B09, hiện đang `REJECTED`)*.
- **Cách hiểu hiện tại:** `N15` nằm ở khu vực chuyển tiếp Tòa F sang cầu thang Tòa E, không phải POI; `E17` đang bị khóa (`REJECTED`) để đảm bảo an toàn.
- **Điểm chưa chắc chắn / mâu thuẫn cần làm rõ:** Hồ sơ khảo sát ban đầu ghi **"cầu thang 9 bậc đá mài đỏ, tay vịn ống kim loại trắng"**, trong khi phản hồi gần nhất của chủ dự án mô tả **"2 bậc rất cao"** tại `N15`.
- **Câu hỏi cho nhóm khảo sát:**
  1. Thực tế trên đoạn hành lang từ `N14` đến chân cầu thang Tòa E (`N15`): có **2 bậc thềm rất cao nằm chắn ngang hành lang**, rồi mới tới **cầu thang 9 bậc lên Tòa E**, hay chỉ có một trong hai?
  2. Nhóm khảo sát xác nhận vẫn giữ `E17` ở trạng thái **`REJECTED` (không dẫn đường qua `N15`)** trong giai đoạn hiện tại phải không?
- **Phương thức xác minh dự kiến:** `[ ]` Trả lời trực tiếp / `[ ]` Cần kiểm tra thực địa đếm lại bậc.
- **Phần trả lời của nhóm khảo sát:**
  - *Cấu trúc bậc thực tế tại `N14 → N15`:* .......................................................................................................
  - *Quyết định giữ `REJECTED` hay mở khảo sát thêm:* .......................................................................................

---

## Khu Vực 2: Sân Trung Tâm & Cột Cờ (Ưu Tiên P0/P1 — Cầu Nối Liên Khu Tây ↔ Đông)

### EQ-04 (Ưu tiên P0 — Cạnh cầu nối chiến lược `N08 ↔ N10`)
- **Node / Cạnh liên quan:** `N08`, `N10` | **`E09` (`N08 → N10`) và chiều ngược tiềm năng `N10 → N08`**.
- **Cách hiểu hiện tại:** `E09` (`NEEDS_SURVEY`, `open_yard`) nối từ góc bồn cây Tòa I bên tay trái (`N08`) băng qua khoảng sân nhựa sang bồn cây trước Tòa B (`N10`). File ảnh tham chiếu `10.cạnh` hiện bị thiếu trên ổ đĩa. (Phân tích đồ thị cho thấy nếu `E09` và chiều ngược `N10 → N08` đủ điều kiện an toàn, toàn bộ khu Đông – Trung tâm – Tây – Bắc sẽ thông tuyến với nhau.)
- **Điểm chưa chắc chắn / mâu thuẫn cần làm rõ:**
  1. Khoảng sân nhựa giữa `N08` và `N10` rộng bao nhiêu, là khoảng trống mở hoàn toàn hay có gờ vỉa hè / mép bồn cây / rãnh thoát nước liên tục hoặc ngắt quãng làm mốc cho gậy trắng?
  2. Từ `N08` hướng sang `N10` là đi thẳng theo hướng từ `N04→N08` lên hay phải chếch trái/phải? Xe máy ra vào bãi xe có cắt ngang đoạn này thường xuyên không?
- **Câu hỏi cho nhóm khảo sát:**
  1. *(Kết nối vật lý & 2 chiều)* Đoạn `N08 ↔ N10` có đi bộ thẳng qua lại hai chiều được không?
  2. *(An toàn tiếp cận & định hướng gậy dò)*
     - Khi đi **`N08 → N10` (`E09`)**: người khiếm thị đứng ở góc bồn cây `N08` lấy hướng như thế nào để đi trúng bồn cây `N10` mà không bị lệch ra giữa sân cờ? Có gờ bó vỉa hè hay vật chuẩn dẫn hướng không?
     - Khi đi chiều ngược **`N10 → N08`**: từ bồn cây trước Tòa B (`N10`), hướng đi và mốc nhận diện khi chạm lại góc bồn cây/vỉa hè Tòa I (`N08`) là gì?
     - Mức độ lưu thông xe máy cắt ngang đoạn này có an toàn cho người khiếm thị đi độc lập không?
- **Phương thức xác minh dự kiến:** `[ ]` Trả lời trực tiếp / `[ ]` Cần kiểm tra thực địa bằng gậy trắng & chụp bổ sung ảnh thay thế `10.cạnh`.
- **Phần trả lời của nhóm khảo sát:**
  - *Hướng & mốc dẫn đường chiều `N08 → N10`:* ...............................................................................................
  - *Hướng & mốc dẫn đường chiều ngược `N10 → N08`:* ......................................................................................
  - *Mật độ xe máy & đánh giá mức độ an toàn:* ................................................................................................

---

### EQ-05 (Ưu tiên P1 — Bốn cạnh hai chiều qua Cột cờ trung tâm `N07`)
- **Node / Cạnh liên quan:** `N07`, `N10`, `N13` *(và đối chiếu `E19`, `E20` đã `REJECTED`)* | **`E21` (`N07 → N10`), `E22` (`N10 → N07`), `E23` (`N07 → N13`), `E24` (`N13 → N07`)**.
- **Cách hiểu hiện tại:** Chủ dự án đã xác nhận kết nối vật lý hai chiều `N07 ↔ N10` và `N07 ↔ N13` (đang để `NEEDS_SURVEY`), đồng thời loại bỏ `N07 ↔ N08` (`E19`) và `N07 ↔ N09` (`E20`) vì đi chéo sân không có điểm tựa.
- **Điểm chưa chắc chắn / mâu thuẫn cần làm rõ:** Dù kết nối vật lý đã được xác nhận, `N07` (bệ cột cờ tròn giữa sân mở `open_yard`) có thể không có tường hay vỉa hè nối liền tới `N10` và `N13`. Hệ thống chưa có thông tin về mốc dẫn hướng để người khiếm thị giữ đúng hướng thẳng giữa `N10 ↔ N07 ↔ N13`.
- **Câu hỏi cho nhóm khảo sát:**
  1. *(Mốc dẫn hướng & bề mặt nền)* Giữa `N10 ↔ N07` (`E21`, `E22`) và `N07 ↔ N13` (`E23`, `E24`), mặt sân có đường ron gạch/bê tông nổi, gờ bồn cây, hay sự khác biệt chất liệu mặt nền nào mà đầu gậy trắng cảm nhận được không, hay hoàn toàn là mặt nhựa/bê tông phẳng trống?
  2. *(Góc chuyển hướng tại `N07`)* Nếu người dùng đi từ Tòa B (`N10`) ra chạm bệ tròn Cột cờ (`N07`) rồi muốn đi tiếp sang hành lang Tòa A (`N13`) (tức `E22 → E23`, và ngược lại `E24 → E21`): hai nhánh này thẳng hàng nhau đi vòng qua bệ cờ, hay tạo góc vuông / góc tù tại bệ cờ?
  3. *(Đánh giá an toàn)* Với điều kiện sân trường thực tế (xe đậu/chạy quanh sân cờ), nhóm khảo sát đánh giá `E21–E24` có đủ an toàn để bật dẫn đường thực tế sau khi bổ sung câu chỉ dẫn, hay chỉ nên giữ ở mức tham khảo (`NEEDS_SURVEY`)?
- **Phương thức xác minh dự kiến:** `[ ]` Trả lời trực tiếp / `[ ]` Cần kiểm tra thực địa với tình huống dò gậy qua sân cờ.
- **Phần trả lời của nhóm khảo sát:**
  - *Đặc điểm mặt sân & mốc cảm nhận trên `N10 ↔ N07` và `N07 ↔ N13`:* ............................................................
  - *Góc chuyển hướng tại bệ Cột cờ `N07` (giữa hướng Tòa B và hướng Tòa A):* .................................................
  - *Kết luận an toàn tiếp cận cho `E21–E24`:* ..................................................................................................

---

## Khu Vực 3: Trục Tây — Cổng Phụ Trái, Tòa I và Tòa C (Ưu Tiên P1 — Xử Lý Xung Đột Hồ Sơ & Mở Chiều Ngược)

### EQ-06 (Ưu tiên P1 — Xác thực hồ sơ `E01`, `E02` và chiều ra Cổng phụ trái)
- **Node / Cạnh liên quan:** `N01`, `N03`, `N04` | **`E01` (`N01 → N03`), `E02` (`N03 → N04`)**.
- **Cách hiểu hiện tại:**
  - `E01` (`READY`, `sidewalk_curb`): Từ Cổng phụ trái (`N01`) đi thẳng dọc bồn cây và vỉa hè bên trái (gờ cao 15–20cm) tới gốc vỉa hè cổng phụ trái (`N03`, có ghế đá; đã bỏ mốc bảng thông báo hội nghị tạm thời).
  - `E02` (`READY`, `open_yard`): Từ `N03` đi thẳng qua mặt sân phẳng (chú ý xe máy) tới đầu bồn cây Tòa I (`N04`).
- **Điểm chưa chắc chắn / mâu thuẫn cần làm rõ:**
  1. **Xung đột trạng thái nguồn của `E02` và `N04`:** Trong `campus.draft.json`, `E02` và `N04` đang mang nhãn `NEEDS_FIELD_VERIFICATION` vì thiếu 2 file ảnh `3.đỉnh` và `5.cạnh` trên ổ đĩa, nhưng trong bản chạy thật `E02` lại đang bật `READY` (phục vụ 2 tuyến `N01→N11` và `N01→N12`).
  2. Ghi chú ảnh `4_đỉnh` trong Excel viết *"nối giữa cổng phụ với bồn cây và quẹo để đi tiếp"*, trong khi `E02` đang ghi hành động là `go_straight` (đi thẳng).
  3. Câu định hướng tại `N01` đang ghi *"quay mặt vào khuôn viên trường theo hướng nam"* chưa được kiểm chứng la bàn, và chưa có chiều đi ra cổng (`N04 → N03 → N01`).
- **Câu hỏi cho nhóm khảo sát:**
  1. *(Xác nhận `E02` đủ chuẩn `READY`)* Dù thiếu file ảnh `3.đỉnh` và `5.cạnh`, nhóm khảo sát có xác nhận từ thực tế là đoạn `N03 → N04` (`E02`) đi thẳng liên tục theo mép vỉa hè bên trái đến chạm bồn cây lớn `N04` (không phải rẽ ngoặt tại `N03`) và đủ an toàn để giữ trạng thái `READY` không?
  2. *(Hướng la bàn tại `N01`)* Khi đứng ở Cổng phụ trái (`N01`, đường Nguyễn Văn Cừ) quay mặt vào sân trường, hướng thực tế là hướng nào (Đông Nam / Tây Bắc / ...), hay nên bỏ từ *"theo hướng nam"* để tránh gây nhầm lẫn?
  3. *(Chiều ngược `N04 → N03 → N01`)* Người khiếm thị có đi ngược từ `N04 → N03 → N01` để ra Cổng phụ trái an toàn được không? Khi đi ngược thì vỉa hè dẫn hướng nằm bên **tay phải**, có vướng barie tự động hay luồng xe máy vào cổng không?
- **Phương thức xác minh dự kiến:** `[ ]` Đủ thông tin trả lời trực tiếp / `[ ]` Cần kiểm tra thực địa (nếu cần đo lại hướng la bàn hoặc chụp bù `3.đỉnh`, `5.cạnh`).
- **Phần trả lời của nhóm khảo sát:**
  - *Xác nhận đường đi & trạng thái `READY` cho `E02` (`N03 → N04`):* ..................................................................
  - *Hướng quay mặt tại `N01` (giữ hay bỏ chữ "hướng nam"):* ...........................................................................
  - *Khả năng & mốc dẫn hướng chiều ngược `N04 → N03 → N01`:* ........................................................................

---

### EQ-07 (Ưu tiên P1 — Hai nhánh song song `E05`/`E06`, khúc rẽ `N08 → N11` (`E13`) và `N11 → N12` (`E14`))
- **Node / Cạnh liên quan:** `N04`, `N08`, `N11`, `N12` | **`E05` (`N04 → N08` đường ngoài), `E06` (`N04 → N08` vỉa hè), `E13` (`N08 → N11`), `E14` (`N11 → N12`)**.
- **Cách hiểu hiện tại:**
  - `E05` (`READY`, `open_yard`): Đường đi ngoài bằng phẳng dọc bồn cây dài (bồn cây bên trái). Hiện thuật toán đang chọn `E05` theo thứ tự mã cạnh (`E05 < E06`).
  - `E06` (`READY`, `sidewalk_curb`, *xung đột hồ sơ gốc do thiếu `5.cạnh`*): Đường trên vỉa hè Tòa I nâng cao 15–20cm (tường Tòa I bên trái, bồn cây bên phải).
  - `E13` (`READY`, đã sửa `action` thành `turn_right_90` trong Phase 3A): Tại `N08` rẽ phải theo vỉa hè Tòa I (dãy ghế đá bên trái) đến cửa Tòa I (`N11`); nếu đi từ nhánh đường ngoài thì tại `N08` dùng gậy dò vỉa hè bên phải trước.
  - `E14` (`READY`, `open_yard`): Từ cửa Tòa I (`N11`) đi thẳng qua khoảng sân phẳng sang sảnh lối vào Tòa C (`N12`).
- **Điểm chưa chắc chắn / mâu thuẫn cần làm rõ:**
  1. Giữa `E05` (đường nhựa phẳng bên ngoài bồn cây) và `E06` (vỉa hè Tòa I cao 15–20cm), nhánh nào tương ứng với cách gọi **"nhánh trái"** và **"nhánh ngoài/phải"** của nhóm khảo sát, và nhánh nào an toàn hơn cho người khiếm thị dùng gậy?
  2. Thao tác chuyển tiếp tại `N08` sang `E13` có khác nhau đáng kể khi đi từ `E05` so với `E06` không (ví dụ: một nhánh phải bước lên gờ vỉa hè 15–20cm và rẽ góc khác)?
  3. `E06` đang thiếu ảnh `5.cạnh` (`NEEDS_FIELD_VERIFICATION` trong bản nháp).
  4. Chưa có các cạnh chiều ngược `N12 → N11`, `N11 → N08`, và `N08 → N04`.
- **Câu hỏi cho nhóm khảo sát:**
  1. *(Đối chiếu `E05` vs `E06` & chọn tuyến ưu tiên)* Xin xác nhận chính xác: khi đi từ `N04` lên `N08`, **nhánh đi trên vỉa hè sát Tòa I (`E06`)** nằm bên trái bồn cây hay bên phải bồn cây? Giữa đi trên vỉa hè `E06` (tránh xe máy nhưng có gờ cao 15–20cm) và đi dưới lòng đường phẳng `E05` (sát mép bồn cây), nhóm khuyên dùng nhánh nào làm tuyến chính cho người khiếm thị, và xác nhận `E06` có đủ chuẩn giữ `READY` không?
  2. *(Thao tác tại `N08` vào `E13`)* Hãy mô tả cụ thể thao tác tại `N08` để vào `N11` cho cả 2 trường hợp:
     - Nếu đi bằng `E06` (trên vỉa hè Tòa I) tới `N08`: đi thẳng tiếp hay rẽ hướng nào để tới `N11`?
     - Nếu đi bằng `E05` (đường ngoài bồn cây) tới `N08`: rẽ hướng nào và bước lên vỉa hè ở đâu để tới `N11`? (Ghế đá trên `E13` nằm bên tay trái hay tay phải người đi?)
  3. *(Chiều ngược `N12 → N11 → N08 → N04`)* Đoạn `N12 → N11` (từ sảnh Tòa C sang cửa Tòa I), `N11 → N08`, và `N08 → N04` có đi ngược lại an toàn được không? Nếu có, tại `N11` và `N08` cần rẽ hướng nào và ghế đá/bồn cây nằm bên tay nào?
- **Phương thức xác minh dự kiến:** `[ ]` Trả lời trực tiếp / `[ ]` Cần kiểm tra thực địa góc rẽ tại `N08` cho từng nhánh `E05` và `E06`.
- **Phần trả lời của nhóm khảo sát:**
  - *Vị trí trái/phải của `E05` vs `E06` & nhánh ưu tiên:* ......................................................................................
  - *Thao tác tại `N08 → N11` khi đến từ `E06` vs khi đến từ `E05`:* ...................................................................
  - *Xác nhận trạng thái `READY` cho `E06`:* .......................................................................................................
  - *Chỉ dẫn chiều ngược `N12 → N11`, `N11 → N08`, `N08 → N04`:* .....................................................................

---

## Khu Vực 4: Trục Đông — Cổng Phụ Phải, Giảng Đường 1 và Tòa A (Ưu Tiên P1/P2)

### EQ-08 (Ưu tiên P1 — Xác thực hồ sơ `E03`, `E04`, `E08` và đối chiếu vỉa hè / đường ngoài GĐ1)
- **Node / Cạnh liên quan:** `N02`, `N05`, `N06`, `N09` | **`E03` (`N02 → N05`), `E04` (`N05 → N06`), `E08` (`N06 → N09`)**.
- **Cách hiểu hiện tại:**
  - `E03` (`READY`, `sidewalk_curb`): Từ Cổng phụ phải (`N02`) đi thẳng dọc vỉa hè bên phải tới `N05`.
  - `E04` (`READY`, `open_yard`, *xung đột hồ sơ gốc do thiếu `12.đỉnh`*): Từ `N05` đi thẳng qua đường sân thoáng tới đầu bồn cây GĐ1 (`N06`).
  - `E08` (`READY`, `sidewalk_curb`, *xung đột hồ sơ gốc do thiếu `8.cạnh`*): Nhánh phải trực tiếp từ `N06 → N09`, đi sát tường GĐ1 bên phải, bồn cây bên trái (vỉa hè cao 15–20cm). Đây hiện là **cạnh `READY` duy nhất** nối qua GĐ1 để phục vụ tuyến `N02 → N13`.
- **Điểm chưa chắc chắn / mâu thuẫn cần làm rõ:**
  1. **Xung đột trạng thái nguồn của `E04`, `E08`, `N05`, `N06`:** Cả `E04` và `E08` đang bật `READY` nhưng trong bản nháp ghi `NEEDS_FIELD_VERIFICATION` do thiếu ảnh `12.đỉnh` và `8.cạnh`.
  2. **Mâu thuẫn chéo giữa hai sheet Excel trên `N06–N09`:** Chủ dự án đã chốt `7.cạnh` = nhánh TRÁI và `8.cạnh` = nhánh PHẢI (`E08`). Tuy nhiên trong Excel cũ, dòng `8.cạnh` ở sheet `Photos` lại ghi chú là *"Đường đi ngoài giảng đường 1"*, còn sheet `Edges` ghi `N06_N09*` là *"vỉa_hè_gờ_bó, sát tường giảng đường 1 bên phải"*. Cần chốt chắc chắn nhánh phải `E08` thực tế là **vỉa hè sát tường GĐ1** hay **đường sân ngoài**.
  3. Chưa có chiều ngược `N09 → N06 → N05 → N02` và chưa kiểm chứng hướng la bàn *"hướng nam"* tại `N02`.
- **Câu hỏi cho nhóm khảo sát:**
  1. *(Chốt bản chất mặt đường `E08` & xác nhận `READY` cho `E04`, `E08`)* Khi đi từ `N06` lên `N09` theo **nhánh bên phải (`E08`)**: đó là lối đi trên **vỉa hè sát tường Giảng đường 1 bên tay phải (bồn cây bên tay trái)** đúng như dữ liệu hiện tại phải không? Nhóm khảo sát có xác nhận `E04` và `E08` thông suốt, an toàn cho người khiếm thị để giữ trạng thái `READY` không?
  2. *(Chiều ngược `N09 → N06 → N05 → N02` & la bàn `N02`)* Có thể đi bộ ngược từ `N09 → N06 → N05 → N02` ra Cổng phụ phải an toàn không (khi đó tường GĐ1 và vỉa hè cổng phụ nằm bên **tay trái**)? Câu định hướng tại `N02` có nên bỏ chữ *"theo hướng nam"* tương tự `N01` không?
- **Phương thức xác minh dự kiến:** `[ ]` Đủ thông tin trả lời trực tiếp / `[ ]` Cần kiểm tra thực địa (nếu cần chụp bù `12.đỉnh`, `8.cạnh`).
- **Phần trả lời của nhóm khảo sát:**
  - *Xác nhận mặt đường `E08` (vỉa hè sát tường GĐ1 hay đường ngoài) & trạng thái `READY` của `E04`, `E08`:* ............
  - *Khả năng & mốc dẫn hướng chiều ngược `N09 → N06 → N05 → N02`:* .............................................................
  - *Hướng quay mặt tại `N02`:* ..........................................................................................................................

---

### EQ-09 (Ưu tiên P1 — Nhánh trái GĐ1 qua `N17` và lối rẽ ngang vào cửa Giảng đường 1 `N18`)
- **Node / Cạnh liên quan:** `N06`, `N17`, `N09`, `N18` | **`E18` (`N06 → N17`), `E07` (`N17 → N09`), `E25` (`N17 → N18`)** *(Nhánh B04 — hiện cả 3 cạnh đều `NEEDS_SURVEY`, làm POI `N18` chưa thể đi đến hoặc đi đi từ bất kỳ đâu)*.
- **Cách hiểu hiện tại:**
  - `E18` (`N06 → N17`): Đi thẳng trên nhánh trái GĐ1 (mặt sân phẳng ngoài bồn cây, bồn cây bên tay phải) tới khe hở giữa hai đoạn bồn cây (`N17`).
  - `E25` (`N17 → N18`): Từ khe bồn cây `N17`, rẽ ngang sang phải (đoạn nhánh ngang không có bồn cây) đi thẳng tới cửa chính Giảng đường 1 (`N18`). File ảnh `8a.cạnh` hiện bị thiếu trên ổ đĩa.
  - `E07` (`N17 → N09`): Từ `N17` tiếp tục đi thẳng dọc đoạn bồn cây thứ hai bên tay phải để tới góc bồn cây `N09`.
- **Điểm chưa chắc chắn / mâu thuẫn cần làm rõ:**
  1. Hành động (`action`) của `E25` hiện đang để tạm là `go_straight`, nhưng người đi từ `N06 → N17` (`E18`) muốn vào `E25` thực chất phải **rẽ phải 90°** lọt qua khe giữa hai bồn cây (còn nếu sau này đi ngược từ `N09 → N17` thì phải **rẽ trái 90°**).
  2. Khe hở tại `N17` rộng khoảng bao nhiêu, người dùng gậy trắng nhận biết khe hở này bằng cách dò mép bồn cây bên phải thấy bồn cây ngắt quãng đúng không?
  3. Từ `N17` đi vào cửa chính GĐ1 (`N18`) trên `E25` có phải băng ngang qua vỉa hè của nhánh phải `E08` (gờ cao 15–20cm) hoặc bậc tam cấp cửa GĐ1 không?
  4. `N18` hiện chưa có bất kỳ cạnh đi ra nào (`N18 → N17`), nên nếu chọn `N18` làm điểm xuất phát thì toàn bộ 8 điểm đích đều báo `NO_ROUTE`.
- **Câu hỏi cho nhóm khảo sát:**
  1. *(Kết nối & thao tác rẽ tại `N17`, `N18`)*
     - Khi đi `N06 → N17` (`E18`), người khiếm thị dò gậy dọc thành bồn cây bên phải và nhận biết `N17` khi **thành bồn cây kết thúc / mở ra khe trống bên phải**, sau đó **rẽ phải 90°** đi thẳng vào cửa chính GĐ1 (`N18`) — mô tả này có chính xác hoàn toàn không?
     - Trên đoạn ngắn `E25` (`N17 → N18`), có gờ vỉa hè hay mấy bậc thềm trước cửa chính Giảng đường 1 (`N18`)?
  2. *(Chiều đi ra từ `N18` và chiều ngược nhánh trái)*
     - Từ cửa chính GĐ1 (`N18`) đi thẳng ra lại khe bồn cây `N17` (`N18 → N17`), rồi rẽ trái về `N06` (`N17 → N06`) hoặc rẽ phải lên `N09` (`N17 → N09` / `E07`) có thông suốt và an toàn cho người khiếm thị không?
- **Phương thức xác minh dự kiến:** `[ ]` Trả lời trực tiếp / `[ ]` Cần kiểm tra thực địa bậc thềm cửa `N18` và chụp bổ sung ảnh thay cho `8a.cạnh`.
- **Phần trả lời của nhóm khảo sát:**
  - *Xác nhận cách dò khe bồn cây `N17` & góc rẽ vào `E25`:* .............................................................................
  - *Bậc thềm / gờ vỉa hè trên `E25` và ngay trước cửa `N18`:* ...........................................................................
  - *Xác nhận đoạn tiếp nối `E07` (`N17 → N09`):* .............................................................................................
  - *Khả năng & chỉ dẫn chiều đi ra `N18 → N17` (về `N06` hoặc lên `N09`):* ..........................................................

---

### EQ-10 (Ưu tiên P1 — Chuỗi thao tác hàng cột chắn inox trên `E10` (`N09 → N13`) và chiều ngược `N13 → N09`)
- **Node / Cạnh liên quan:** `N09`, `N13` | **`E10` (`N09 → N13` — hiện đang `READY`) và chiều ngược tiềm năng `N13 → N09`**.
- **Cách hiểu hiện tại:** Từ góc bồn cây `N09` rẽ phải hướng về hàng cột chắn inox, đi thẳng tới chạm cột chắn, rồi rẽ phải giữ hàng cột chắn bên tay phải để tiến đến lối vào hành lang Tòa A (`N13`).
- **Điểm chưa chắc chắn / mâu thuẫn cần làm rõ:**
  1. **Kiểm tra hình học khúc rẽ thứ hai tại hàng cột chắn inox:** Nếu hàng cột chắn inox chạy dọc bên phải đường nối `N09`–`N13` (ngăn cách với bãi xe bên phải), khi người đi từ `N09` **rẽ phải** để tiến ngang tới chạm hàng cột chắn, lúc chạm cột chắn trước mặt: để quay đầu hướng về cửa hành lang Tòa A (`N13`) sao cho **hàng cột chắn nằm ở bên tay phải của mình**, người đi thực tế phải **rẽ trái** (quay mặt lại hướng Tòa A, giữ cột bên phải) hay **rẽ phải**? *(Đây là chi tiết cực kỳ quan trọng vì nếu nhầm trái/phải ở nhịp thứ hai, người khiếm thị sẽ đi ngược ra phía bãi xe thay vì vào Tòa A!)*
  2. Hiện `N13` không có lối quay lại `N09` (`N13 → N09`), khiến người đang ở Tòa A không thể đi ra Cổng phụ phải (`N02`) hay sang Giảng đường 1 (`N18`).
- **Câu hỏi cho nhóm khảo sát:**
  1. *(Xác nhận chính xác trái/phải nhịp rẽ thứ 2 trên `E10`)* Xin nhóm khảo sát hình dung hoặc đứng thử tại góc bồn cây `N09` nhìn về Tòa A:
     - Nhịp 1: Từ `N09` rẽ **phải** (hay chếch phải) đi tới chạm hàng cột chắn inox.
     - Nhịp 2: Ngay khi gậy chạm hàng cột chắn inox, người đi phải quay hướng **TRÁI** hay hướng **PHẢI** để mặt hướng vào hành lang mái vòm Tòa A (`N13`) và hàng cột inox nằm dọc bên tay phải?
  2. *(Chiều ngược `N13 → N09`)* Khi xuất phát từ lối vào hành lang Tòa A (`N13`, quay lưng vào hành lang Tòa A, nhìn ra sân): hàng cột chắn inox nằm bên **tay trái** người đi phải không? Có thể đi dọc hàng cột chắn inox bên tay trái về lại góc bồn cây `N09` an toàn không, và điểm kết thúc hàng cột để nhận ra `N09` như thế nào?
- **Phương thức xác minh dự kiến:** `[ ]` Trả lời trực tiếp nếu nhớ rõ hình học thực tế / `[x]` **Khuyến nghị kiểm tra nhanh tại chỗ 2 phút** để chốt tuyệt đối hướng quay nhịp 2.
- **Phần trả lời của nhóm khảo sát:**
  - *Nhịp 1 & Nhịp 2 chính xác trên `E10` (`N09 → N13`):* ...................................................................................
  - *Khả năng & chỉ dẫn chiều ngược `N13 → N09` (hàng cột nằm bên tay nào, rẽ thế nào về `N09`):* .........................
  - *Lưu ý thêm về xe máy đậu sát hàng cột inox:* ..............................................................................................

---

## 4. Tóm Tắt Thứ Tự Ưu Tiên Thực Hiện Cho Nhóm Khảo Sát

1. **Đợt 1 (Ưu tiên cao nhất — mở khóa nhiều tuyến nhất):** Trả lời **EQ-01** (`E15`, `E16`), **EQ-04** (`E09` & chiều ngược `N10→N08`), và **EQ-02** (`E11` vs `E12`). Chỉ riêng 3 câu này có thể nâng số tuyến hợp lệ từ **4 lên 16–28+ tuyến**.
2. **Đợt 2 (Đảm bảo độ chính xác tuyệt đối cho các tuyến đang chạy & mở khóa Giảng đường 1):** Trả lời **EQ-10** (nhịp rẽ thứ 2 tại cột inox `E10`), **EQ-07** (`E05`/`E06`/`E13`), **EQ-09** (`E18`/`E25`/`E07` vào GĐ1 `N18`), cùng xác nhận hồ sơ **EQ-06** và **EQ-08**.
3. **Đợt 3 (Hoàn thiện sân cờ & ranh giới cầu thang Tòa E):** Trả lời **EQ-05** (`E21`–`E24` qua `N07`) và **EQ-03** (`E17`).
