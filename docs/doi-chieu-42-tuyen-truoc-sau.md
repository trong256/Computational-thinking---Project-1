# Voice Navigator · Đối chiếu 42 tuyến từ góc nhìn người đi bộ

Chạy trên bản làm việc android-ui-ux ngày 01/12/2026. Có 7 điểm chọn, 42 tuyến có thứ tự, 177 lượt đi qua 33 cạnh khác nhau. 261 bước trước sửa, 382 bước sau sửa. Chuỗi cạnh giữ nguyên trên 42/42 tuyến, đối chiếu độc lập bằng tìm kiếm theo chiều rộng trên đồ thị có hướng chỉ dùng cạnh READY.

Có 106 bước yêu cầu xác nhận hướng hoặc nhánh đi, thuộc 22 cạnh và 41 tuyến. Tất cả 33 cạnh thực dùng đều thiếu số đo chiều dài. Dấu — trong bảng tuyến chỉ có nghĩa là không phát sinh yêu cầu xác nhận riêng ở bước ấy.

Đã so lời sinh qua campus_nav_android_bridge.route với hai đầu cạnh, trạng thái cạnh, mốc nhận diện, ghi chú, giới hạn 30 từ/2 câu. Có 10 lượt đi qua cạnh nay giữ lại nguyên ghi chú từng bị mất (không tính E13 đã hiệu chỉnh phía của mép vỉa hè). Android lấy instruction_vi làm nội dung chính của cả chữ hiển thị và thông báo trợ năng. Bảng ghi phần chỉ dẫn, chưa gồm số thứ tự và lời kết do giao diện thêm. Chưa nghe thử trên điện thoại hoặc đi thử tại cơ sở.

Nguồn đối chiếu: data/surveyed/campus.surveyed.json, routing_config.surveyed.json, sơ đồ mặt bằng trong docs. Mã SHA-256 của bản đồ sau chỉnh: bdd7d93e45f9e2d9e8c6224d997528c4950138dc9f2a19edf74d68a1178a211e. Nội dung cũ lấy từ lần chạy trước khi thay đổi trong cùng bản làm việc.

## Điểm cần khảo sát

- E13: đi từ N04 lên N08 rồi sang Tòa I, sơ đồ đặt nhánh đến Tòa I về trái của người nhìn theo trục đi lên. Ghi chú xác nhận ở E13 ghi rẽ phải hoặc dò vỉa hè bên phải tùy nhánh. Cần đi thử từng đường vào, xác định vị trí đứng và hướng mặt trước khi mô tả phía rẽ.
- E10: ghi chú khảo sát phân biệt lần đổi hướng để tiếp cận hàng cột và lần rẽ khi đã đến cột. Chưa có xác nhận hướng vào từ cả E40 và E45. Giữ thao tác sau khi đã xác định hàng cột, cảnh báo xe đậu và cọc tiêu.
- E44/E45/E46: chiều lưu thông đã có xác nhận của chủ dự án nhưng còn thiếu cách phân biệt đầu nhánh bằng gậy hoặc mốc chạm. “Trái/phải” trong tên bồn cây là nhãn cố định trên sơ đồ.
- N07 mang trạng thái PREVIEW_ONLY, N10 mang trạng thái NEEDS_SURVEY trong khi có các cạnh READY và bộ định tuyến hiện vẫn sử dụng. Cần đối chiếu tình trạng ngoài thực địa trước khi coi các tuyến qua đây là dùng độc lập được.
- Các cạnh NEEDS_SURVEY ngoài 42 tuyến: E11, E12, E15, E16. Các cạnh REJECTED ngoài tuyến: E17, E19, E20.

| Cạnh | Đầu vào gặp trên 42 tuyến | Nội dung cần xác nhận | Số bước |
|---|---|---|---:|
| E09 | E05, E36, E44, E46 | Dừng lại và nhờ xác nhận hướng qua sân tới bồn cây trước tòa nhà trước khi đi tiếp. | 5 |
| E10 | E40, E45 | Dừng lại và nhờ xác nhận lối đến hàng cột chắn trước khi đi tiếp. | 5 |
| E13 | E05, E26, E46 | Dừng lại và nhờ xác nhận lối lên vỉa hè có ghế đá trước khi đi tiếp. | 10 |
| E14 | E13 | Dừng lại và nhờ xác nhận hướng qua sân đến bậc thang trước khi đi tiếp. | 5 |
| E21 | E24 | Dừng lại và nhờ xác nhận hướng qua sân đến bồn cây trước khi đi tiếp. | 1 |
| E22 | xuất phát | Dừng lại và nhờ xác nhận hướng qua sân đến bệ cột cờ trước khi đi tiếp. | 1 |
| E23 | E22 | Dừng lại và nhờ xác nhận hướng qua sân đến hàng cột trước khi đi tiếp. | 1 |
| E24 | xuất phát | Dừng lại và nhờ xác nhận hướng qua sân đến bệ cột cờ trước khi đi tiếp. | 1 |
| E26 | xuất phát | Dừng lại và nhờ xác nhận hướng qua sân tới dãy bồn cây dài trước khi đi tiếp. | 5 |
| E31 | E26, E36, E44, E46 | Dừng lại và nhờ xác nhận nhánh dọc dãy bồn cây ngoài sân trước khi đi tiếp. | 6 |
| E33 | E35, E45 | Dừng lại và nhờ xác nhận nhánh dọc dãy bồn cây dẫn đến khe hở trước khi đi tiếp. | 5 |
| E34 | E43 | Dừng lại và nhờ xác nhận chiều vỉa hè dẫn về phía cổng trước khi đi tiếp. | 1 |
| E35 | xuất phát | Dừng lại và nhờ xác nhận lối ra sân dọc hàng cột chắn trước khi đi tiếp. | 5 |
| E36 | xuất phát | Dừng lại và nhờ xác nhận vỉa hè có hàng ghế đá trước khi đi tiếp. | 5 |
| E37 | xuất phát | Dừng lại và nhờ xác nhận hướng qua sân đến sảnh có ghế đá trước khi đi tiếp. | 1 |
| E40 | E43 | Dừng lại và nhờ xác nhận chiều vỉa hè dẫn tới cuối dãy bồn cây trước khi đi tiếp. | 5 |
| E41 | E35, E45 | Dừng lại và nhờ xác nhận nhánh vỉa hè dẫn đến lối ngang trước khi đi tiếp. | 5 |
| E42 | E08, E41 | Dừng lại và nhờ xác nhận nhánh lối ngang dẫn về Giảng đường 1 trước khi đi tiếp. | 6 |
| E43 | xuất phát | Dừng lại và nhờ xác nhận đầu lối ngang dẫn ra vỉa hè trước khi đi tiếp. | 6 |
| E44 | xuất phát | Dừng lại và nhờ xác nhận đầu nhánh một chiều trước Tòa I trước khi đi tiếp. | 5 |
| E45 | E05, E26, E36, E44 | Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp. | 11 |
| E46 | E35, E40 | Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp. | 11 |

## Cổng phụ trái → Cổng phụ phải (N01 → N02)

Bản đồ: N01 → N03 → N04 → N08 → N09 → N17 → N06 → N05 → N02

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại Cổng phụ trái, quay mặt vào trong khuôn viên trường. | 1. Bạn đang đứng tại Cổng phụ trái, quay mặt vào trong khuôn viên trường. | — |
| E01 · N01 → N03 | 2. Đi thẳng, dọc theo bồn cây và vỉa hè bên trái. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. | 2. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. Đi vào sân trường, men theo bồn cây và vỉa hè bên trái. | — |
| E02 · N03 → N04 | 3. Đi thẳng, dọc theo vỉa hè bên trái, qua khoảng sân tới đầu dãy bồn cây phía trước. Sân phẳng, chú ý xe máy qua lại. | 3. Sân phẳng, chú ý xe máy qua lại. Men theo vỉa hè bên trái, rồi qua sân đến đầu dãy bồn cây. | — |
| E05 · N04 → N08 | 4. Đi thẳng, dọc theo dãy bồn cây dài bên trái cho đến hết bồn cây. Đường sân ngoài bằng phẳng. | 4. Đường sân ngoài bằng phẳng. Đi dọc dãy bồn cây bên trái đến hết dãy. | — |
| E45 · N08 → N09 | 5. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây phải. | 5. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>6. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 5 · lối ngang sang dãy bồn cây đối diện (đến từ E05) |
| E33 · N09 → N17 | 6. Tiếp tục, dọc theo dãy bồn cây cho đến khe hở giữa hai bồn cây. Mặt sân ngoài bằng phẳng. | 7. Dừng lại và nhờ xác nhận nhánh dọc dãy bồn cây dẫn đến khe hở trước khi đi tiếp.<br>8. Mặt sân ngoài bằng phẳng. Men theo dãy bồn cây đến khe hở giữa hai bồn. | Bước 7 · nhánh dọc dãy bồn cây dẫn đến khe hở (đến từ E45) |
| E38 · N17 → N06 | 7. Tiếp tục, dọc theo dãy bồn cây phía sân cho đến hết bồn cây. Mặt sân ngoài bằng phẳng. | 9. Mặt sân ngoài bằng phẳng. Theo dãy bồn cây phía sân đến hết dãy. | — |
| E30 · N06 → N05 | 8. Tiếp tục, dọc theo mép sân phẳng tới đoạn vỉa hè phía trước. Sân rộng, chú ý xe máy qua lại. | 10. Sân rộng, chú ý xe máy qua lại. Men theo mép sân đến vỉa hè. | — |
| E29 · N05 → N02 | 9. Tiếp tục, dọc theo vỉa hè ra phía Cổng phụ phải. Vỉa hè có gờ bó bê tông. | 11. Vỉa hè có gờ bó bê tông. Theo vỉa hè ra Cổng phụ phải. | — |
| Đến nơi | 10. Bạn đã đến Cổng phụ phải, nhận biết bằng trụ cổng trắng có đèn cầu và gờ tường. | 12. Bạn đã đến Cổng phụ phải, nhận biết bằng trụ cổng trắng có đèn cầu và gờ tường. | — |

## Cổng phụ trái → Tòa B (N01 → N10)

Bản đồ: N01 → N03 → N04 → N08 → N10

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại Cổng phụ trái, quay mặt vào trong khuôn viên trường. | 1. Bạn đang đứng tại Cổng phụ trái, quay mặt vào trong khuôn viên trường. | — |
| E01 · N01 → N03 | 2. Đi thẳng, dọc theo bồn cây và vỉa hè bên trái. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. | 2. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. Đi vào sân trường, men theo bồn cây và vỉa hè bên trái. | — |
| E02 · N03 → N04 | 3. Đi thẳng, dọc theo vỉa hè bên trái, qua khoảng sân tới đầu dãy bồn cây phía trước. Sân phẳng, chú ý xe máy qua lại. | 3. Sân phẳng, chú ý xe máy qua lại. Men theo vỉa hè bên trái, rồi qua sân đến đầu dãy bồn cây. | — |
| E05 · N04 → N08 | 4. Đi thẳng, dọc theo dãy bồn cây dài bên trái cho đến hết bồn cây. Đường sân ngoài bằng phẳng. | 4. Đường sân ngoài bằng phẳng. Đi dọc dãy bồn cây bên trái đến hết dãy. | — |
| E09 · N08 → N10 | 5. Đi thẳng, dọc theo khoảng sân nhựa phẳng từ cuối dãy bồn cây sang bồn cây phía trước. Mặt sân nhựa bằng phẳng. | 5. Dừng lại và nhờ xác nhận hướng qua sân tới bồn cây trước tòa nhà trước khi đi tiếp.<br>6. Mặt sân nhựa bằng phẳng. Từ cuối dãy bồn cây, đi qua sân nhựa đến bồn cây trước tòa nhà. | Bước 5 · hướng qua sân tới bồn cây trước tòa nhà (đến từ E05) |
| Đến nơi | 6. Bạn đã đến bồn cây trước Tòa B. Hành lang cao hơn mặt sân, hãy quay mặt vào tòa nhà khi bước lên. | 7. Bạn đã đến bồn cây trước Tòa B. Hành lang cao hơn mặt sân. | — |

## Cổng phụ trái → Tòa I (N01 → N11)

Bản đồ: N01 → N03 → N04 → N08 → N11

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại Cổng phụ trái, quay mặt vào trong khuôn viên trường. | 1. Bạn đang đứng tại Cổng phụ trái, quay mặt vào trong khuôn viên trường. | — |
| E01 · N01 → N03 | 2. Đi thẳng, dọc theo bồn cây và vỉa hè bên trái. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. | 2. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. Đi vào sân trường, men theo bồn cây và vỉa hè bên trái. | — |
| E02 · N03 → N04 | 3. Đi thẳng, dọc theo vỉa hè bên trái, qua khoảng sân tới đầu dãy bồn cây phía trước. Sân phẳng, chú ý xe máy qua lại. | 3. Sân phẳng, chú ý xe máy qua lại. Men theo vỉa hè bên trái, rồi qua sân đến đầu dãy bồn cây. | — |
| E05 · N04 → N08 | 4. Đi thẳng, dọc theo dãy bồn cây dài bên trái cho đến hết bồn cây. Đường sân ngoài bằng phẳng. | 4. Đường sân ngoài bằng phẳng. Đi dọc dãy bồn cây bên trái đến hết dãy. | — |
| E13 · N08 → N11 | 5. Rẽ phải, dọc theo vỉa hè có ghế đá bên trái đến sảnh phía trước. Cuối bồn cây dùng gậy dò vỉa hè bên phải. | 5. Dừng lại và nhờ xác nhận lối lên vỉa hè có ghế đá trước khi đi tiếp.<br>6. Ở cuối bồn cây, dùng gậy dò mép vỉa hè. Khi đã xác định được vỉa hè dẫn đến sảnh, đi theo vỉa hè đó.<br>7. Dãy ghế đá ở bên trái theo chiều đi đến sảnh. | Bước 5 · lối lên vỉa hè có ghế đá (đến từ E05) |
| Đến nơi | 6. Bạn đã đến cửa vào Tòa I, nhận biết bằng dãy ghế đá và hành lang phía trước. | 8. Bạn đã đến cửa vào Tòa I, nhận biết bằng dãy ghế đá và hành lang phía trước. | — |

## Cổng phụ trái → Tòa C (N01 → N12)

Bản đồ: N01 → N03 → N04 → N08 → N11 → N12

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại Cổng phụ trái, quay mặt vào trong khuôn viên trường. | 1. Bạn đang đứng tại Cổng phụ trái, quay mặt vào trong khuôn viên trường. | — |
| E01 · N01 → N03 | 2. Đi thẳng, dọc theo bồn cây và vỉa hè bên trái. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. | 2. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. Đi vào sân trường, men theo bồn cây và vỉa hè bên trái. | — |
| E02 · N03 → N04 | 3. Đi thẳng, dọc theo vỉa hè bên trái, qua khoảng sân tới đầu dãy bồn cây phía trước. Sân phẳng, chú ý xe máy qua lại. | 3. Sân phẳng, chú ý xe máy qua lại. Men theo vỉa hè bên trái, rồi qua sân đến đầu dãy bồn cây. | — |
| E05 · N04 → N08 | 4. Đi thẳng, dọc theo dãy bồn cây dài bên trái cho đến hết bồn cây. Đường sân ngoài bằng phẳng. | 4. Đường sân ngoài bằng phẳng. Đi dọc dãy bồn cây bên trái đến hết dãy. | — |
| E13 · N08 → N11 | 5. Rẽ phải, dọc theo vỉa hè có ghế đá bên trái đến sảnh phía trước. Cuối bồn cây dùng gậy dò vỉa hè bên phải. | 5. Dừng lại và nhờ xác nhận lối lên vỉa hè có ghế đá trước khi đi tiếp.<br>6. Ở cuối bồn cây, dùng gậy dò mép vỉa hè. Khi đã xác định được vỉa hè dẫn đến sảnh, đi theo vỉa hè đó.<br>7. Dãy ghế đá ở bên trái theo chiều đi đến sảnh. | Bước 5 · lối lên vỉa hè có ghế đá (đến từ E05) |
| E14 · N11 → N12 | 6. Đi thẳng, dọc theo khoảng sân phẳng phía trước tới bậc thang hành lang Tòa C. Mặt sân chuyển tiếp bằng phẳng. | 8. Dừng lại và nhờ xác nhận hướng qua sân đến bậc thang trước khi đi tiếp.<br>9. Mặt sân chuyển tiếp bằng phẳng. Đi qua sân đến chân bậc thang trước hành lang Tòa C. | Bước 8 · hướng qua sân đến bậc thang (đến từ E13) |
| Đến nơi | 7. Bạn đã đến cửa hành lang Tòa C, bậc thang lên sảnh nằm ngay phía trước. | 10. Bạn đã đến cửa hành lang Tòa C, bậc thang lên sảnh nằm ngay phía trước. | — |

## Cổng phụ trái → Tòa A (N01 → N13)

Bản đồ: N01 → N03 → N04 → N08 → N09 → N13

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại Cổng phụ trái, quay mặt vào trong khuôn viên trường. | 1. Bạn đang đứng tại Cổng phụ trái, quay mặt vào trong khuôn viên trường. | — |
| E01 · N01 → N03 | 2. Đi thẳng, dọc theo bồn cây và vỉa hè bên trái. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. | 2. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. Đi vào sân trường, men theo bồn cây và vỉa hè bên trái. | — |
| E02 · N03 → N04 | 3. Đi thẳng, dọc theo vỉa hè bên trái, qua khoảng sân tới đầu dãy bồn cây phía trước. Sân phẳng, chú ý xe máy qua lại. | 3. Sân phẳng, chú ý xe máy qua lại. Men theo vỉa hè bên trái, rồi qua sân đến đầu dãy bồn cây. | — |
| E05 · N04 → N08 | 4. Đi thẳng, dọc theo dãy bồn cây dài bên trái cho đến hết bồn cây. Đường sân ngoài bằng phẳng. | 4. Đường sân ngoài bằng phẳng. Đi dọc dãy bồn cây bên trái đến hết dãy. | — |
| E45 · N08 → N09 | 5. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây phải. | 5. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>6. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 5 · lối ngang sang dãy bồn cây đối diện (đến từ E05) |
| E10 · N09 → N13 | 6. Rẽ phải, dọc theo hàng cột chắn kim loại, đi thẳng tới cột chắn rồi rẽ phải giữ cột bên phải đến hành lang mái vòm. | 7. Dừng lại và nhờ xác nhận lối đến hàng cột chắn trước khi đi tiếp.<br>8. Mặt đường phẳng, chú ý xe máy đậu bên phải và cọc tiêu cảnh báo. Khi đã xác định được lối, đi tới hàng cột chắn kim loại.<br>9. Tới hàng cột, rẽ phải giữ cột bên phải đến hành lang mái vòm. | Bước 7 · lối đến hàng cột chắn (đến từ E45) |
| Đến nơi | 7. Bạn đã đến lối vào hành lang mái vòm Tòa A, có hàng cột chắn kim loại cạnh bãi xe. | 10. Bạn đã đến lối vào hành lang mái vòm Tòa A, có hàng cột chắn kim loại cạnh bãi xe. | — |

## Cổng phụ trái → Giảng đường 1 (N01 → N18)

Bản đồ: N01 → N03 → N04 → N08 → N09 → N19 → N18

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại Cổng phụ trái, quay mặt vào trong khuôn viên trường. | 1. Bạn đang đứng tại Cổng phụ trái, quay mặt vào trong khuôn viên trường. | — |
| E01 · N01 → N03 | 2. Đi thẳng, dọc theo bồn cây và vỉa hè bên trái. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. | 2. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. Đi vào sân trường, men theo bồn cây và vỉa hè bên trái. | — |
| E02 · N03 → N04 | 3. Đi thẳng, dọc theo vỉa hè bên trái, qua khoảng sân tới đầu dãy bồn cây phía trước. Sân phẳng, chú ý xe máy qua lại. | 3. Sân phẳng, chú ý xe máy qua lại. Men theo vỉa hè bên trái, rồi qua sân đến đầu dãy bồn cây. | — |
| E05 · N04 → N08 | 4. Đi thẳng, dọc theo dãy bồn cây dài bên trái cho đến hết bồn cây. Đường sân ngoài bằng phẳng. | 4. Đường sân ngoài bằng phẳng. Đi dọc dãy bồn cây bên trái đến hết dãy. | — |
| E45 · N08 → N09 | 5. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây phải. | 5. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>6. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 5 · lối ngang sang dãy bồn cây đối diện (đến từ E05) |
| E41 · N09 → N19 | 6. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà tới ngã rẽ lối ngang. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 7. Dừng lại và nhờ xác nhận nhánh vỉa hè dẫn đến lối ngang trước khi đi tiếp.<br>8. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường đến chỗ giao với lối ngang. | Bước 7 · nhánh vỉa hè dẫn đến lối ngang (đến từ E45) |
| E42 · N19 → N18 | 7. Tiếp tục, dọc theo lối đi ngang về phía tòa nhà Giảng đường 1. Lối đi ngang bằng phẳng. | 9. Dừng lại và nhờ xác nhận nhánh lối ngang dẫn về Giảng đường 1 trước khi đi tiếp.<br>10. Lối đi ngang bằng phẳng. Theo lối ngang đến Giảng đường 1. | Bước 9 · nhánh lối ngang dẫn về Giảng đường 1 (đến từ E41) |
| Đến nơi | 8. Bạn đã đến cuối lối đi ngang, ngay trước tòa nhà Giảng đường 1. | 11. Bạn đã đến cuối lối đi ngang, ngay trước tòa nhà Giảng đường 1. | — |

## Cổng phụ phải → Cổng phụ trái (N02 → N01)

Bản đồ: N02 → N05 → N06 → N19 → N09 → N08 → N04 → N03 → N01

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại Cổng phụ phải, quay mặt vào trong khuôn viên trường. | 1. Bạn đang đứng tại Cổng phụ phải, quay mặt vào trong khuôn viên trường. | — |
| E03 · N02 → N05 | 2. Đi thẳng, dọc theo vỉa hè bên phải. Vỉa hè bên phải có gờ bó bê tông. | 2. Vỉa hè bên phải có gờ bó bê tông. Đi vào sân trường, men theo vỉa hè bên phải. | — |
| E04 · N05 → N06 | 3. Đi thẳng, dọc theo vỉa hè bên phải, qua khoảng sân tới đầu dãy bồn cây phía trước. Sân rộng, chú ý xe máy qua lại. | 3. Sân rộng, chú ý xe máy qua lại. Men theo vỉa hè bên phải, rồi qua sân đến đầu dãy bồn cây. | — |
| E08 · N06 → N19 | 4. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà bên phải tới ngã rẽ lối ngang. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 4. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường bên phải đến chỗ giao với lối ngang. | — |
| E40 · N19 → N09 | 5. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà cho đến cuối dãy bồn cây. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 5. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường đến cuối dãy bồn cây. | — |
| E46 · N09 → N08 | 6. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây trái. | 6. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>7. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 6 · lối ngang sang dãy bồn cây đối diện (đến từ E40) |
| E31 · N08 → N04 | 7. Tiếp tục, dọc theo dãy bồn cây dài ngoài sân cho đến hết bồn cây. Đường sân ngoài bằng phẳng. | 8. Dừng lại và nhờ xác nhận nhánh dọc dãy bồn cây ngoài sân trước khi đi tiếp.<br>9. Đường sân ngoài bằng phẳng. Men theo dãy bồn cây ngoài sân đến hết dãy. | Bước 8 · nhánh dọc dãy bồn cây ngoài sân (đến từ E46) |
| E28 · N04 → N03 | 8. Tiếp tục, dọc theo mép sân phẳng tới đoạn vỉa hè phía trước. Sân phẳng, chú ý xe máy qua lại. | 10. Sân phẳng, chú ý xe máy qua lại. Men theo mép sân đến vỉa hè. | — |
| E27 · N03 → N01 | 9. Tiếp tục, dọc theo vỉa hè ra phía Cổng phụ trái. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. | 11. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. Theo vỉa hè ra Cổng phụ trái. | — |
| Đến nơi | 10. Bạn đã đến Cổng phụ trái, nhận biết bằng trụ cổng trắng và thanh chắn tự động. | 12. Bạn đã đến Cổng phụ trái, nhận biết bằng trụ cổng trắng và thanh chắn tự động. | — |

## Cổng phụ phải → Tòa B (N02 → N10)

Bản đồ: N02 → N05 → N06 → N19 → N09 → N08 → N10

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại Cổng phụ phải, quay mặt vào trong khuôn viên trường. | 1. Bạn đang đứng tại Cổng phụ phải, quay mặt vào trong khuôn viên trường. | — |
| E03 · N02 → N05 | 2. Đi thẳng, dọc theo vỉa hè bên phải. Vỉa hè bên phải có gờ bó bê tông. | 2. Vỉa hè bên phải có gờ bó bê tông. Đi vào sân trường, men theo vỉa hè bên phải. | — |
| E04 · N05 → N06 | 3. Đi thẳng, dọc theo vỉa hè bên phải, qua khoảng sân tới đầu dãy bồn cây phía trước. Sân rộng, chú ý xe máy qua lại. | 3. Sân rộng, chú ý xe máy qua lại. Men theo vỉa hè bên phải, rồi qua sân đến đầu dãy bồn cây. | — |
| E08 · N06 → N19 | 4. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà bên phải tới ngã rẽ lối ngang. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 4. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường bên phải đến chỗ giao với lối ngang. | — |
| E40 · N19 → N09 | 5. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà cho đến cuối dãy bồn cây. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 5. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường đến cuối dãy bồn cây. | — |
| E46 · N09 → N08 | 6. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây trái. | 6. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>7. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 6 · lối ngang sang dãy bồn cây đối diện (đến từ E40) |
| E09 · N08 → N10 | 7. Đi thẳng, dọc theo khoảng sân nhựa phẳng từ cuối dãy bồn cây sang bồn cây phía trước. Mặt sân nhựa bằng phẳng. | 8. Dừng lại và nhờ xác nhận hướng qua sân tới bồn cây trước tòa nhà trước khi đi tiếp.<br>9. Mặt sân nhựa bằng phẳng. Từ cuối dãy bồn cây, đi qua sân nhựa đến bồn cây trước tòa nhà. | Bước 8 · hướng qua sân tới bồn cây trước tòa nhà (đến từ E46) |
| Đến nơi | 8. Bạn đã đến bồn cây trước Tòa B. Hành lang cao hơn mặt sân, hãy quay mặt vào tòa nhà khi bước lên. | 10. Bạn đã đến bồn cây trước Tòa B. Hành lang cao hơn mặt sân. | — |

## Cổng phụ phải → Tòa I (N02 → N11)

Bản đồ: N02 → N05 → N06 → N19 → N09 → N08 → N11

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại Cổng phụ phải, quay mặt vào trong khuôn viên trường. | 1. Bạn đang đứng tại Cổng phụ phải, quay mặt vào trong khuôn viên trường. | — |
| E03 · N02 → N05 | 2. Đi thẳng, dọc theo vỉa hè bên phải. Vỉa hè bên phải có gờ bó bê tông. | 2. Vỉa hè bên phải có gờ bó bê tông. Đi vào sân trường, men theo vỉa hè bên phải. | — |
| E04 · N05 → N06 | 3. Đi thẳng, dọc theo vỉa hè bên phải, qua khoảng sân tới đầu dãy bồn cây phía trước. Sân rộng, chú ý xe máy qua lại. | 3. Sân rộng, chú ý xe máy qua lại. Men theo vỉa hè bên phải, rồi qua sân đến đầu dãy bồn cây. | — |
| E08 · N06 → N19 | 4. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà bên phải tới ngã rẽ lối ngang. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 4. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường bên phải đến chỗ giao với lối ngang. | — |
| E40 · N19 → N09 | 5. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà cho đến cuối dãy bồn cây. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 5. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường đến cuối dãy bồn cây. | — |
| E46 · N09 → N08 | 6. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây trái. | 6. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>7. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 6 · lối ngang sang dãy bồn cây đối diện (đến từ E40) |
| E13 · N08 → N11 | 7. Rẽ phải, dọc theo vỉa hè có ghế đá bên trái đến sảnh phía trước. Cuối bồn cây dùng gậy dò vỉa hè bên phải. | 8. Dừng lại và nhờ xác nhận lối lên vỉa hè có ghế đá trước khi đi tiếp.<br>9. Ở cuối bồn cây, dùng gậy dò mép vỉa hè. Khi đã xác định được vỉa hè dẫn đến sảnh, đi theo vỉa hè đó.<br>10. Dãy ghế đá ở bên trái theo chiều đi đến sảnh. | Bước 8 · lối lên vỉa hè có ghế đá (đến từ E46) |
| Đến nơi | 8. Bạn đã đến cửa vào Tòa I, nhận biết bằng dãy ghế đá và hành lang phía trước. | 11. Bạn đã đến cửa vào Tòa I, nhận biết bằng dãy ghế đá và hành lang phía trước. | — |

## Cổng phụ phải → Tòa C (N02 → N12)

Bản đồ: N02 → N05 → N06 → N19 → N09 → N08 → N11 → N12

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại Cổng phụ phải, quay mặt vào trong khuôn viên trường. | 1. Bạn đang đứng tại Cổng phụ phải, quay mặt vào trong khuôn viên trường. | — |
| E03 · N02 → N05 | 2. Đi thẳng, dọc theo vỉa hè bên phải. Vỉa hè bên phải có gờ bó bê tông. | 2. Vỉa hè bên phải có gờ bó bê tông. Đi vào sân trường, men theo vỉa hè bên phải. | — |
| E04 · N05 → N06 | 3. Đi thẳng, dọc theo vỉa hè bên phải, qua khoảng sân tới đầu dãy bồn cây phía trước. Sân rộng, chú ý xe máy qua lại. | 3. Sân rộng, chú ý xe máy qua lại. Men theo vỉa hè bên phải, rồi qua sân đến đầu dãy bồn cây. | — |
| E08 · N06 → N19 | 4. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà bên phải tới ngã rẽ lối ngang. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 4. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường bên phải đến chỗ giao với lối ngang. | — |
| E40 · N19 → N09 | 5. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà cho đến cuối dãy bồn cây. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 5. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường đến cuối dãy bồn cây. | — |
| E46 · N09 → N08 | 6. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây trái. | 6. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>7. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 6 · lối ngang sang dãy bồn cây đối diện (đến từ E40) |
| E13 · N08 → N11 | 7. Rẽ phải, dọc theo vỉa hè có ghế đá bên trái đến sảnh phía trước. Cuối bồn cây dùng gậy dò vỉa hè bên phải. | 8. Dừng lại và nhờ xác nhận lối lên vỉa hè có ghế đá trước khi đi tiếp.<br>9. Ở cuối bồn cây, dùng gậy dò mép vỉa hè. Khi đã xác định được vỉa hè dẫn đến sảnh, đi theo vỉa hè đó.<br>10. Dãy ghế đá ở bên trái theo chiều đi đến sảnh. | Bước 8 · lối lên vỉa hè có ghế đá (đến từ E46) |
| E14 · N11 → N12 | 8. Đi thẳng, dọc theo khoảng sân phẳng phía trước tới bậc thang hành lang Tòa C. Mặt sân chuyển tiếp bằng phẳng. | 11. Dừng lại và nhờ xác nhận hướng qua sân đến bậc thang trước khi đi tiếp.<br>12. Mặt sân chuyển tiếp bằng phẳng. Đi qua sân đến chân bậc thang trước hành lang Tòa C. | Bước 11 · hướng qua sân đến bậc thang (đến từ E13) |
| Đến nơi | 9. Bạn đã đến cửa hành lang Tòa C, bậc thang lên sảnh nằm ngay phía trước. | 13. Bạn đã đến cửa hành lang Tòa C, bậc thang lên sảnh nằm ngay phía trước. | — |

## Cổng phụ phải → Tòa A (N02 → N13)

Bản đồ: N02 → N05 → N06 → N19 → N09 → N13

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại Cổng phụ phải, quay mặt vào trong khuôn viên trường. | 1. Bạn đang đứng tại Cổng phụ phải, quay mặt vào trong khuôn viên trường. | — |
| E03 · N02 → N05 | 2. Đi thẳng, dọc theo vỉa hè bên phải. Vỉa hè bên phải có gờ bó bê tông. | 2. Vỉa hè bên phải có gờ bó bê tông. Đi vào sân trường, men theo vỉa hè bên phải. | — |
| E04 · N05 → N06 | 3. Đi thẳng, dọc theo vỉa hè bên phải, qua khoảng sân tới đầu dãy bồn cây phía trước. Sân rộng, chú ý xe máy qua lại. | 3. Sân rộng, chú ý xe máy qua lại. Men theo vỉa hè bên phải, rồi qua sân đến đầu dãy bồn cây. | — |
| E08 · N06 → N19 | 4. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà bên phải tới ngã rẽ lối ngang. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 4. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường bên phải đến chỗ giao với lối ngang. | — |
| E40 · N19 → N09 | 5. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà cho đến cuối dãy bồn cây. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 5. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường đến cuối dãy bồn cây. | — |
| E10 · N09 → N13 | 6. Rẽ phải, dọc theo hàng cột chắn kim loại, đi thẳng tới cột chắn rồi rẽ phải giữ cột bên phải đến hành lang mái vòm. | 6. Dừng lại và nhờ xác nhận lối đến hàng cột chắn trước khi đi tiếp.<br>7. Mặt đường phẳng, chú ý xe máy đậu bên phải và cọc tiêu cảnh báo. Khi đã xác định được lối, đi tới hàng cột chắn kim loại.<br>8. Tới hàng cột, rẽ phải giữ cột bên phải đến hành lang mái vòm. | Bước 6 · lối đến hàng cột chắn (đến từ E40) |
| Đến nơi | 7. Bạn đã đến lối vào hành lang mái vòm Tòa A, có hàng cột chắn kim loại cạnh bãi xe. | 9. Bạn đã đến lối vào hành lang mái vòm Tòa A, có hàng cột chắn kim loại cạnh bãi xe. | — |

## Cổng phụ phải → Giảng đường 1 (N02 → N18)

Bản đồ: N02 → N05 → N06 → N19 → N18

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại Cổng phụ phải, quay mặt vào trong khuôn viên trường. | 1. Bạn đang đứng tại Cổng phụ phải, quay mặt vào trong khuôn viên trường. | — |
| E03 · N02 → N05 | 2. Đi thẳng, dọc theo vỉa hè bên phải. Vỉa hè bên phải có gờ bó bê tông. | 2. Vỉa hè bên phải có gờ bó bê tông. Đi vào sân trường, men theo vỉa hè bên phải. | — |
| E04 · N05 → N06 | 3. Đi thẳng, dọc theo vỉa hè bên phải, qua khoảng sân tới đầu dãy bồn cây phía trước. Sân rộng, chú ý xe máy qua lại. | 3. Sân rộng, chú ý xe máy qua lại. Men theo vỉa hè bên phải, rồi qua sân đến đầu dãy bồn cây. | — |
| E08 · N06 → N19 | 4. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà bên phải tới ngã rẽ lối ngang. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 4. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường bên phải đến chỗ giao với lối ngang. | — |
| E42 · N19 → N18 | 5. Tiếp tục, dọc theo lối đi ngang về phía tòa nhà Giảng đường 1. Lối đi ngang bằng phẳng. | 5. Dừng lại và nhờ xác nhận nhánh lối ngang dẫn về Giảng đường 1 trước khi đi tiếp.<br>6. Lối đi ngang bằng phẳng. Theo lối ngang đến Giảng đường 1. | Bước 5 · nhánh lối ngang dẫn về Giảng đường 1 (đến từ E08) |
| Đến nơi | 6. Bạn đã đến cuối lối đi ngang, ngay trước tòa nhà Giảng đường 1. | 7. Bạn đã đến cuối lối đi ngang, ngay trước tòa nhà Giảng đường 1. | — |

## Tòa B → Cổng phụ trái (N10 → N01)

Bản đồ: N10 → N08 → N04 → N03 → N01

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đứng tại bồn cây trước Tòa B, quay mặt vào tường Tòa B. Chậu cây chắn phía trước, hãy đi vòng qua để vào hành lang. | 1. Bạn đứng tại bồn cây trước Tòa B. Có chậu cây chắn phía trước khi bạn quay mặt vào tường tòa nhà. | — |
| E26 · N10 → N08 | 2. Đi thẳng, dọc theo khoảng sân nhựa phẳng từ bồn cây sang đầu dãy bồn cây dài phía trước. Mặt sân nhựa bằng phẳng. | 2. Dừng lại và nhờ xác nhận hướng qua sân tới dãy bồn cây dài trước khi đi tiếp.<br>3. Mặt sân nhựa bằng phẳng. Từ bồn cây, đi qua sân nhựa đến đầu dãy bồn cây dài. | Bước 2 · hướng qua sân tới dãy bồn cây dài (đến từ điểm xuất phát) |
| E31 · N08 → N04 | 3. Tiếp tục, dọc theo dãy bồn cây dài ngoài sân cho đến hết bồn cây. Đường sân ngoài bằng phẳng. | 4. Dừng lại và nhờ xác nhận nhánh dọc dãy bồn cây ngoài sân trước khi đi tiếp.<br>5. Đường sân ngoài bằng phẳng. Men theo dãy bồn cây ngoài sân đến hết dãy. | Bước 4 · nhánh dọc dãy bồn cây ngoài sân (đến từ E26) |
| E28 · N04 → N03 | 4. Tiếp tục, dọc theo mép sân phẳng tới đoạn vỉa hè phía trước. Sân phẳng, chú ý xe máy qua lại. | 6. Sân phẳng, chú ý xe máy qua lại. Men theo mép sân đến vỉa hè. | — |
| E27 · N03 → N01 | 5. Tiếp tục, dọc theo vỉa hè ra phía Cổng phụ trái. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. | 7. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. Theo vỉa hè ra Cổng phụ trái. | — |
| Đến nơi | 6. Bạn đã đến Cổng phụ trái, nhận biết bằng trụ cổng trắng và thanh chắn tự động. | 8. Bạn đã đến Cổng phụ trái, nhận biết bằng trụ cổng trắng và thanh chắn tự động. | — |

## Tòa B → Cổng phụ phải (N10 → N02)

Bản đồ: N10 → N08 → N09 → N17 → N06 → N05 → N02

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đứng tại bồn cây trước Tòa B, quay mặt vào tường Tòa B. Chậu cây chắn phía trước, hãy đi vòng qua để vào hành lang. | 1. Bạn đứng tại bồn cây trước Tòa B. Có chậu cây chắn phía trước khi bạn quay mặt vào tường tòa nhà. | — |
| E26 · N10 → N08 | 2. Đi thẳng, dọc theo khoảng sân nhựa phẳng từ bồn cây sang đầu dãy bồn cây dài phía trước. Mặt sân nhựa bằng phẳng. | 2. Dừng lại và nhờ xác nhận hướng qua sân tới dãy bồn cây dài trước khi đi tiếp.<br>3. Mặt sân nhựa bằng phẳng. Từ bồn cây, đi qua sân nhựa đến đầu dãy bồn cây dài. | Bước 2 · hướng qua sân tới dãy bồn cây dài (đến từ điểm xuất phát) |
| E45 · N08 → N09 | 3. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây phải. | 4. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>5. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 4 · lối ngang sang dãy bồn cây đối diện (đến từ E26) |
| E33 · N09 → N17 | 4. Tiếp tục, dọc theo dãy bồn cây cho đến khe hở giữa hai bồn cây. Mặt sân ngoài bằng phẳng. | 6. Dừng lại và nhờ xác nhận nhánh dọc dãy bồn cây dẫn đến khe hở trước khi đi tiếp.<br>7. Mặt sân ngoài bằng phẳng. Men theo dãy bồn cây đến khe hở giữa hai bồn. | Bước 6 · nhánh dọc dãy bồn cây dẫn đến khe hở (đến từ E45) |
| E38 · N17 → N06 | 5. Tiếp tục, dọc theo dãy bồn cây phía sân cho đến hết bồn cây. Mặt sân ngoài bằng phẳng. | 8. Mặt sân ngoài bằng phẳng. Theo dãy bồn cây phía sân đến hết dãy. | — |
| E30 · N06 → N05 | 6. Tiếp tục, dọc theo mép sân phẳng tới đoạn vỉa hè phía trước. Sân rộng, chú ý xe máy qua lại. | 9. Sân rộng, chú ý xe máy qua lại. Men theo mép sân đến vỉa hè. | — |
| E29 · N05 → N02 | 7. Tiếp tục, dọc theo vỉa hè ra phía Cổng phụ phải. Vỉa hè có gờ bó bê tông. | 10. Vỉa hè có gờ bó bê tông. Theo vỉa hè ra Cổng phụ phải. | — |
| Đến nơi | 8. Bạn đã đến Cổng phụ phải, nhận biết bằng trụ cổng trắng có đèn cầu và gờ tường. | 11. Bạn đã đến Cổng phụ phải, nhận biết bằng trụ cổng trắng có đèn cầu và gờ tường. | — |

## Tòa B → Tòa I (N10 → N11)

Bản đồ: N10 → N08 → N11

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đứng tại bồn cây trước Tòa B, quay mặt vào tường Tòa B. Chậu cây chắn phía trước, hãy đi vòng qua để vào hành lang. | 1. Bạn đứng tại bồn cây trước Tòa B. Có chậu cây chắn phía trước khi bạn quay mặt vào tường tòa nhà. | — |
| E26 · N10 → N08 | 2. Đi thẳng, dọc theo khoảng sân nhựa phẳng từ bồn cây sang đầu dãy bồn cây dài phía trước. Mặt sân nhựa bằng phẳng. | 2. Dừng lại và nhờ xác nhận hướng qua sân tới dãy bồn cây dài trước khi đi tiếp.<br>3. Mặt sân nhựa bằng phẳng. Từ bồn cây, đi qua sân nhựa đến đầu dãy bồn cây dài. | Bước 2 · hướng qua sân tới dãy bồn cây dài (đến từ điểm xuất phát) |
| E13 · N08 → N11 | 3. Rẽ phải, dọc theo vỉa hè có ghế đá bên trái đến sảnh phía trước. Cuối bồn cây dùng gậy dò vỉa hè bên phải. | 4. Dừng lại và nhờ xác nhận lối lên vỉa hè có ghế đá trước khi đi tiếp.<br>5. Ở cuối bồn cây, dùng gậy dò mép vỉa hè. Khi đã xác định được vỉa hè dẫn đến sảnh, đi theo vỉa hè đó.<br>6. Dãy ghế đá ở bên trái theo chiều đi đến sảnh. | Bước 4 · lối lên vỉa hè có ghế đá (đến từ E26) |
| Đến nơi | 4. Bạn đã đến cửa vào Tòa I, nhận biết bằng dãy ghế đá và hành lang phía trước. | 7. Bạn đã đến cửa vào Tòa I, nhận biết bằng dãy ghế đá và hành lang phía trước. | — |

## Tòa B → Tòa C (N10 → N12)

Bản đồ: N10 → N08 → N11 → N12

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đứng tại bồn cây trước Tòa B, quay mặt vào tường Tòa B. Chậu cây chắn phía trước, hãy đi vòng qua để vào hành lang. | 1. Bạn đứng tại bồn cây trước Tòa B. Có chậu cây chắn phía trước khi bạn quay mặt vào tường tòa nhà. | — |
| E26 · N10 → N08 | 2. Đi thẳng, dọc theo khoảng sân nhựa phẳng từ bồn cây sang đầu dãy bồn cây dài phía trước. Mặt sân nhựa bằng phẳng. | 2. Dừng lại và nhờ xác nhận hướng qua sân tới dãy bồn cây dài trước khi đi tiếp.<br>3. Mặt sân nhựa bằng phẳng. Từ bồn cây, đi qua sân nhựa đến đầu dãy bồn cây dài. | Bước 2 · hướng qua sân tới dãy bồn cây dài (đến từ điểm xuất phát) |
| E13 · N08 → N11 | 3. Rẽ phải, dọc theo vỉa hè có ghế đá bên trái đến sảnh phía trước. Cuối bồn cây dùng gậy dò vỉa hè bên phải. | 4. Dừng lại và nhờ xác nhận lối lên vỉa hè có ghế đá trước khi đi tiếp.<br>5. Ở cuối bồn cây, dùng gậy dò mép vỉa hè. Khi đã xác định được vỉa hè dẫn đến sảnh, đi theo vỉa hè đó.<br>6. Dãy ghế đá ở bên trái theo chiều đi đến sảnh. | Bước 4 · lối lên vỉa hè có ghế đá (đến từ E26) |
| E14 · N11 → N12 | 4. Đi thẳng, dọc theo khoảng sân phẳng phía trước tới bậc thang hành lang Tòa C. Mặt sân chuyển tiếp bằng phẳng. | 7. Dừng lại và nhờ xác nhận hướng qua sân đến bậc thang trước khi đi tiếp.<br>8. Mặt sân chuyển tiếp bằng phẳng. Đi qua sân đến chân bậc thang trước hành lang Tòa C. | Bước 7 · hướng qua sân đến bậc thang (đến từ E13) |
| Đến nơi | 5. Bạn đã đến cửa hành lang Tòa C, bậc thang lên sảnh nằm ngay phía trước. | 9. Bạn đã đến cửa hành lang Tòa C, bậc thang lên sảnh nằm ngay phía trước. | — |

## Tòa B → Tòa A (N10 → N13)

Bản đồ: N10 → N07 → N13

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đứng tại bồn cây trước Tòa B, quay mặt vào tường Tòa B. Chậu cây chắn phía trước, hãy đi vòng qua để vào hành lang. | 1. Bạn đứng tại bồn cây trước Tòa B. Có chậu cây chắn phía trước khi bạn quay mặt vào tường tòa nhà. | — |
| E22 · N10 → N07 | 2. Đi thẳng, dọc theo lối sân phẳng từ bồn cây tới bệ cột cờ giữa sân. Mặt sân thoáng phẳng. | 2. Dừng lại và nhờ xác nhận hướng qua sân đến bệ cột cờ trước khi đi tiếp.<br>3. Mặt sân thoáng phẳng. Từ bồn cây, đi qua sân đến bệ cột cờ. | Bước 2 · hướng qua sân đến bệ cột cờ (đến từ điểm xuất phát) |
| E23 · N07 → N13 | 3. Đi thẳng, dọc theo lối sân phẳng từ bệ cột cờ tới hàng cột hành lang phía trước. Mặt sân thoáng phẳng. | 4. Dừng lại và nhờ xác nhận hướng qua sân đến hàng cột trước khi đi tiếp.<br>5. Mặt sân thoáng phẳng. Từ bệ cột cờ, đi qua sân đến hàng cột hành lang. | Bước 4 · hướng qua sân đến hàng cột (đến từ E22) |
| Đến nơi | 4. Bạn đã đến lối vào hành lang mái vòm Tòa A, có hàng cột chắn kim loại cạnh bãi xe. | 6. Bạn đã đến lối vào hành lang mái vòm Tòa A, có hàng cột chắn kim loại cạnh bãi xe. | — |

## Tòa B → Giảng đường 1 (N10 → N18)

Bản đồ: N10 → N08 → N09 → N19 → N18

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đứng tại bồn cây trước Tòa B, quay mặt vào tường Tòa B. Chậu cây chắn phía trước, hãy đi vòng qua để vào hành lang. | 1. Bạn đứng tại bồn cây trước Tòa B. Có chậu cây chắn phía trước khi bạn quay mặt vào tường tòa nhà. | — |
| E26 · N10 → N08 | 2. Đi thẳng, dọc theo khoảng sân nhựa phẳng từ bồn cây sang đầu dãy bồn cây dài phía trước. Mặt sân nhựa bằng phẳng. | 2. Dừng lại và nhờ xác nhận hướng qua sân tới dãy bồn cây dài trước khi đi tiếp.<br>3. Mặt sân nhựa bằng phẳng. Từ bồn cây, đi qua sân nhựa đến đầu dãy bồn cây dài. | Bước 2 · hướng qua sân tới dãy bồn cây dài (đến từ điểm xuất phát) |
| E45 · N08 → N09 | 3. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây phải. | 4. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>5. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 4 · lối ngang sang dãy bồn cây đối diện (đến từ E26) |
| E41 · N09 → N19 | 4. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà tới ngã rẽ lối ngang. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 6. Dừng lại và nhờ xác nhận nhánh vỉa hè dẫn đến lối ngang trước khi đi tiếp.<br>7. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường đến chỗ giao với lối ngang. | Bước 6 · nhánh vỉa hè dẫn đến lối ngang (đến từ E45) |
| E42 · N19 → N18 | 5. Tiếp tục, dọc theo lối đi ngang về phía tòa nhà Giảng đường 1. Lối đi ngang bằng phẳng. | 8. Dừng lại và nhờ xác nhận nhánh lối ngang dẫn về Giảng đường 1 trước khi đi tiếp.<br>9. Lối đi ngang bằng phẳng. Theo lối ngang đến Giảng đường 1. | Bước 8 · nhánh lối ngang dẫn về Giảng đường 1 (đến từ E41) |
| Đến nơi | 6. Bạn đã đến cuối lối đi ngang, ngay trước tòa nhà Giảng đường 1. | 10. Bạn đã đến cuối lối đi ngang, ngay trước tòa nhà Giảng đường 1. | — |

## Tòa I → Cổng phụ trái (N11 → N01)

Bản đồ: N11 → N08 → N04 → N03 → N01

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại cửa vào Tòa I, quay mặt ra khoảng sân và bậc thang đối diện. | 1. Bạn đang đứng tại cửa vào Tòa I, quay mặt ra khoảng sân và bậc thang đối diện. | — |
| E36 · N11 → N08 | 2. Tiếp tục, dọc theo vỉa hè có hàng ghế đá đến góc cuối dãy bồn cây. Chú ý mép vỉa hè tại bồn cây. | 2. Dừng lại và nhờ xác nhận vỉa hè có hàng ghế đá trước khi đi tiếp.<br>3. Chú ý mép vỉa hè tại bồn cây. Theo vỉa hè có hàng ghế đá đến góc cuối dãy bồn cây. | Bước 2 · vỉa hè có hàng ghế đá (đến từ điểm xuất phát) |
| E31 · N08 → N04 | 3. Tiếp tục, dọc theo dãy bồn cây dài ngoài sân cho đến hết bồn cây. Đường sân ngoài bằng phẳng. | 4. Dừng lại và nhờ xác nhận nhánh dọc dãy bồn cây ngoài sân trước khi đi tiếp.<br>5. Đường sân ngoài bằng phẳng. Men theo dãy bồn cây ngoài sân đến hết dãy. | Bước 4 · nhánh dọc dãy bồn cây ngoài sân (đến từ E36) |
| E28 · N04 → N03 | 4. Tiếp tục, dọc theo mép sân phẳng tới đoạn vỉa hè phía trước. Sân phẳng, chú ý xe máy qua lại. | 6. Sân phẳng, chú ý xe máy qua lại. Men theo mép sân đến vỉa hè. | — |
| E27 · N03 → N01 | 5. Tiếp tục, dọc theo vỉa hè ra phía Cổng phụ trái. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. | 7. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. Theo vỉa hè ra Cổng phụ trái. | — |
| Đến nơi | 6. Bạn đã đến Cổng phụ trái, nhận biết bằng trụ cổng trắng và thanh chắn tự động. | 8. Bạn đã đến Cổng phụ trái, nhận biết bằng trụ cổng trắng và thanh chắn tự động. | — |

## Tòa I → Cổng phụ phải (N11 → N02)

Bản đồ: N11 → N08 → N09 → N17 → N06 → N05 → N02

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại cửa vào Tòa I, quay mặt ra khoảng sân và bậc thang đối diện. | 1. Bạn đang đứng tại cửa vào Tòa I, quay mặt ra khoảng sân và bậc thang đối diện. | — |
| E36 · N11 → N08 | 2. Tiếp tục, dọc theo vỉa hè có hàng ghế đá đến góc cuối dãy bồn cây. Chú ý mép vỉa hè tại bồn cây. | 2. Dừng lại và nhờ xác nhận vỉa hè có hàng ghế đá trước khi đi tiếp.<br>3. Chú ý mép vỉa hè tại bồn cây. Theo vỉa hè có hàng ghế đá đến góc cuối dãy bồn cây. | Bước 2 · vỉa hè có hàng ghế đá (đến từ điểm xuất phát) |
| E45 · N08 → N09 | 3. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây phải. | 4. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>5. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 4 · lối ngang sang dãy bồn cây đối diện (đến từ E36) |
| E33 · N09 → N17 | 4. Tiếp tục, dọc theo dãy bồn cây cho đến khe hở giữa hai bồn cây. Mặt sân ngoài bằng phẳng. | 6. Dừng lại và nhờ xác nhận nhánh dọc dãy bồn cây dẫn đến khe hở trước khi đi tiếp.<br>7. Mặt sân ngoài bằng phẳng. Men theo dãy bồn cây đến khe hở giữa hai bồn. | Bước 6 · nhánh dọc dãy bồn cây dẫn đến khe hở (đến từ E45) |
| E38 · N17 → N06 | 5. Tiếp tục, dọc theo dãy bồn cây phía sân cho đến hết bồn cây. Mặt sân ngoài bằng phẳng. | 8. Mặt sân ngoài bằng phẳng. Theo dãy bồn cây phía sân đến hết dãy. | — |
| E30 · N06 → N05 | 6. Tiếp tục, dọc theo mép sân phẳng tới đoạn vỉa hè phía trước. Sân rộng, chú ý xe máy qua lại. | 9. Sân rộng, chú ý xe máy qua lại. Men theo mép sân đến vỉa hè. | — |
| E29 · N05 → N02 | 7. Tiếp tục, dọc theo vỉa hè ra phía Cổng phụ phải. Vỉa hè có gờ bó bê tông. | 10. Vỉa hè có gờ bó bê tông. Theo vỉa hè ra Cổng phụ phải. | — |
| Đến nơi | 8. Bạn đã đến Cổng phụ phải, nhận biết bằng trụ cổng trắng có đèn cầu và gờ tường. | 11. Bạn đã đến Cổng phụ phải, nhận biết bằng trụ cổng trắng có đèn cầu và gờ tường. | — |

## Tòa I → Tòa B (N11 → N10)

Bản đồ: N11 → N08 → N10

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại cửa vào Tòa I, quay mặt ra khoảng sân và bậc thang đối diện. | 1. Bạn đang đứng tại cửa vào Tòa I, quay mặt ra khoảng sân và bậc thang đối diện. | — |
| E36 · N11 → N08 | 2. Tiếp tục, dọc theo vỉa hè có hàng ghế đá đến góc cuối dãy bồn cây. Chú ý mép vỉa hè tại bồn cây. | 2. Dừng lại và nhờ xác nhận vỉa hè có hàng ghế đá trước khi đi tiếp.<br>3. Chú ý mép vỉa hè tại bồn cây. Theo vỉa hè có hàng ghế đá đến góc cuối dãy bồn cây. | Bước 2 · vỉa hè có hàng ghế đá (đến từ điểm xuất phát) |
| E09 · N08 → N10 | 3. Đi thẳng, dọc theo khoảng sân nhựa phẳng từ cuối dãy bồn cây sang bồn cây phía trước. Mặt sân nhựa bằng phẳng. | 4. Dừng lại và nhờ xác nhận hướng qua sân tới bồn cây trước tòa nhà trước khi đi tiếp.<br>5. Mặt sân nhựa bằng phẳng. Từ cuối dãy bồn cây, đi qua sân nhựa đến bồn cây trước tòa nhà. | Bước 4 · hướng qua sân tới bồn cây trước tòa nhà (đến từ E36) |
| Đến nơi | 4. Bạn đã đến bồn cây trước Tòa B. Hành lang cao hơn mặt sân, hãy quay mặt vào tòa nhà khi bước lên. | 6. Bạn đã đến bồn cây trước Tòa B. Hành lang cao hơn mặt sân. | — |

## Tòa I → Tòa C (N11 → N12)

Bản đồ: N11 → N12

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại cửa vào Tòa I, quay mặt ra khoảng sân và bậc thang đối diện. | 1. Bạn đang đứng tại cửa vào Tòa I, quay mặt ra khoảng sân và bậc thang đối diện. | — |
| E14 · N11 → N12 | 2. Đi thẳng, dọc theo khoảng sân phẳng phía trước tới bậc thang hành lang Tòa C. Mặt sân chuyển tiếp bằng phẳng. | 2. Mặt sân chuyển tiếp bằng phẳng. Đi qua sân đến chân bậc thang trước hành lang Tòa C. | — |
| Đến nơi | 3. Bạn đã đến cửa hành lang Tòa C, bậc thang lên sảnh nằm ngay phía trước. | 3. Bạn đã đến cửa hành lang Tòa C, bậc thang lên sảnh nằm ngay phía trước. | — |

## Tòa I → Tòa A (N11 → N13)

Bản đồ: N11 → N08 → N09 → N13

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại cửa vào Tòa I, quay mặt ra khoảng sân và bậc thang đối diện. | 1. Bạn đang đứng tại cửa vào Tòa I, quay mặt ra khoảng sân và bậc thang đối diện. | — |
| E36 · N11 → N08 | 2. Tiếp tục, dọc theo vỉa hè có hàng ghế đá đến góc cuối dãy bồn cây. Chú ý mép vỉa hè tại bồn cây. | 2. Dừng lại và nhờ xác nhận vỉa hè có hàng ghế đá trước khi đi tiếp.<br>3. Chú ý mép vỉa hè tại bồn cây. Theo vỉa hè có hàng ghế đá đến góc cuối dãy bồn cây. | Bước 2 · vỉa hè có hàng ghế đá (đến từ điểm xuất phát) |
| E45 · N08 → N09 | 3. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây phải. | 4. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>5. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 4 · lối ngang sang dãy bồn cây đối diện (đến từ E36) |
| E10 · N09 → N13 | 4. Rẽ phải, dọc theo hàng cột chắn kim loại, đi thẳng tới cột chắn rồi rẽ phải giữ cột bên phải đến hành lang mái vòm. | 6. Dừng lại và nhờ xác nhận lối đến hàng cột chắn trước khi đi tiếp.<br>7. Mặt đường phẳng, chú ý xe máy đậu bên phải và cọc tiêu cảnh báo. Khi đã xác định được lối, đi tới hàng cột chắn kim loại.<br>8. Tới hàng cột, rẽ phải giữ cột bên phải đến hành lang mái vòm. | Bước 6 · lối đến hàng cột chắn (đến từ E45) |
| Đến nơi | 5. Bạn đã đến lối vào hành lang mái vòm Tòa A, có hàng cột chắn kim loại cạnh bãi xe. | 9. Bạn đã đến lối vào hành lang mái vòm Tòa A, có hàng cột chắn kim loại cạnh bãi xe. | — |

## Tòa I → Giảng đường 1 (N11 → N18)

Bản đồ: N11 → N08 → N09 → N19 → N18

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại cửa vào Tòa I, quay mặt ra khoảng sân và bậc thang đối diện. | 1. Bạn đang đứng tại cửa vào Tòa I, quay mặt ra khoảng sân và bậc thang đối diện. | — |
| E36 · N11 → N08 | 2. Tiếp tục, dọc theo vỉa hè có hàng ghế đá đến góc cuối dãy bồn cây. Chú ý mép vỉa hè tại bồn cây. | 2. Dừng lại và nhờ xác nhận vỉa hè có hàng ghế đá trước khi đi tiếp.<br>3. Chú ý mép vỉa hè tại bồn cây. Theo vỉa hè có hàng ghế đá đến góc cuối dãy bồn cây. | Bước 2 · vỉa hè có hàng ghế đá (đến từ điểm xuất phát) |
| E45 · N08 → N09 | 3. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây phải. | 4. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>5. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 4 · lối ngang sang dãy bồn cây đối diện (đến từ E36) |
| E41 · N09 → N19 | 4. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà tới ngã rẽ lối ngang. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 6. Dừng lại và nhờ xác nhận nhánh vỉa hè dẫn đến lối ngang trước khi đi tiếp.<br>7. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường đến chỗ giao với lối ngang. | Bước 6 · nhánh vỉa hè dẫn đến lối ngang (đến từ E45) |
| E42 · N19 → N18 | 5. Tiếp tục, dọc theo lối đi ngang về phía tòa nhà Giảng đường 1. Lối đi ngang bằng phẳng. | 8. Dừng lại và nhờ xác nhận nhánh lối ngang dẫn về Giảng đường 1 trước khi đi tiếp.<br>9. Lối đi ngang bằng phẳng. Theo lối ngang đến Giảng đường 1. | Bước 8 · nhánh lối ngang dẫn về Giảng đường 1 (đến từ E41) |
| Đến nơi | 6. Bạn đã đến cuối lối đi ngang, ngay trước tòa nhà Giảng đường 1. | 10. Bạn đã đến cuối lối đi ngang, ngay trước tòa nhà Giảng đường 1. | — |

## Tòa C → Cổng phụ trái (N12 → N01)

Bản đồ: N12 → N08 → N04 → N03 → N01

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại bậc thang trước sảnh Tòa C. | 1. Bạn đang đứng tại bậc thang trước sảnh Tòa C. | — |
| E44 · N12 → N08 | 2. Tiếp tục, dọc theo nhánh một chiều trước Tòa I đến cuối bồn cây trái. | 2. Dừng lại và nhờ xác nhận đầu nhánh một chiều trước Tòa I trước khi đi tiếp.<br>3. Theo nhánh một chiều trước Tòa I đến cuối dãy bồn cây. | Bước 2 · đầu nhánh một chiều trước Tòa I (đến từ điểm xuất phát) |
| E31 · N08 → N04 | 3. Tiếp tục, dọc theo dãy bồn cây dài ngoài sân cho đến hết bồn cây. Đường sân ngoài bằng phẳng. | 4. Dừng lại và nhờ xác nhận nhánh dọc dãy bồn cây ngoài sân trước khi đi tiếp.<br>5. Đường sân ngoài bằng phẳng. Men theo dãy bồn cây ngoài sân đến hết dãy. | Bước 4 · nhánh dọc dãy bồn cây ngoài sân (đến từ E44) |
| E28 · N04 → N03 | 4. Tiếp tục, dọc theo mép sân phẳng tới đoạn vỉa hè phía trước. Sân phẳng, chú ý xe máy qua lại. | 6. Sân phẳng, chú ý xe máy qua lại. Men theo mép sân đến vỉa hè. | — |
| E27 · N03 → N01 | 5. Tiếp tục, dọc theo vỉa hè ra phía Cổng phụ trái. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. | 7. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. Theo vỉa hè ra Cổng phụ trái. | — |
| Đến nơi | 6. Bạn đã đến Cổng phụ trái, nhận biết bằng trụ cổng trắng và thanh chắn tự động. | 8. Bạn đã đến Cổng phụ trái, nhận biết bằng trụ cổng trắng và thanh chắn tự động. | — |

## Tòa C → Cổng phụ phải (N12 → N02)

Bản đồ: N12 → N08 → N09 → N17 → N06 → N05 → N02

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại bậc thang trước sảnh Tòa C. | 1. Bạn đang đứng tại bậc thang trước sảnh Tòa C. | — |
| E44 · N12 → N08 | 2. Tiếp tục, dọc theo nhánh một chiều trước Tòa I đến cuối bồn cây trái. | 2. Dừng lại và nhờ xác nhận đầu nhánh một chiều trước Tòa I trước khi đi tiếp.<br>3. Theo nhánh một chiều trước Tòa I đến cuối dãy bồn cây. | Bước 2 · đầu nhánh một chiều trước Tòa I (đến từ điểm xuất phát) |
| E45 · N08 → N09 | 3. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây phải. | 4. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>5. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 4 · lối ngang sang dãy bồn cây đối diện (đến từ E44) |
| E33 · N09 → N17 | 4. Tiếp tục, dọc theo dãy bồn cây cho đến khe hở giữa hai bồn cây. Mặt sân ngoài bằng phẳng. | 6. Dừng lại và nhờ xác nhận nhánh dọc dãy bồn cây dẫn đến khe hở trước khi đi tiếp.<br>7. Mặt sân ngoài bằng phẳng. Men theo dãy bồn cây đến khe hở giữa hai bồn. | Bước 6 · nhánh dọc dãy bồn cây dẫn đến khe hở (đến từ E45) |
| E38 · N17 → N06 | 5. Tiếp tục, dọc theo dãy bồn cây phía sân cho đến hết bồn cây. Mặt sân ngoài bằng phẳng. | 8. Mặt sân ngoài bằng phẳng. Theo dãy bồn cây phía sân đến hết dãy. | — |
| E30 · N06 → N05 | 6. Tiếp tục, dọc theo mép sân phẳng tới đoạn vỉa hè phía trước. Sân rộng, chú ý xe máy qua lại. | 9. Sân rộng, chú ý xe máy qua lại. Men theo mép sân đến vỉa hè. | — |
| E29 · N05 → N02 | 7. Tiếp tục, dọc theo vỉa hè ra phía Cổng phụ phải. Vỉa hè có gờ bó bê tông. | 10. Vỉa hè có gờ bó bê tông. Theo vỉa hè ra Cổng phụ phải. | — |
| Đến nơi | 8. Bạn đã đến Cổng phụ phải, nhận biết bằng trụ cổng trắng có đèn cầu và gờ tường. | 11. Bạn đã đến Cổng phụ phải, nhận biết bằng trụ cổng trắng có đèn cầu và gờ tường. | — |

## Tòa C → Tòa B (N12 → N10)

Bản đồ: N12 → N08 → N10

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại bậc thang trước sảnh Tòa C. | 1. Bạn đang đứng tại bậc thang trước sảnh Tòa C. | — |
| E44 · N12 → N08 | 2. Tiếp tục, dọc theo nhánh một chiều trước Tòa I đến cuối bồn cây trái. | 2. Dừng lại và nhờ xác nhận đầu nhánh một chiều trước Tòa I trước khi đi tiếp.<br>3. Theo nhánh một chiều trước Tòa I đến cuối dãy bồn cây. | Bước 2 · đầu nhánh một chiều trước Tòa I (đến từ điểm xuất phát) |
| E09 · N08 → N10 | 3. Đi thẳng, dọc theo khoảng sân nhựa phẳng từ cuối dãy bồn cây sang bồn cây phía trước. Mặt sân nhựa bằng phẳng. | 4. Dừng lại và nhờ xác nhận hướng qua sân tới bồn cây trước tòa nhà trước khi đi tiếp.<br>5. Mặt sân nhựa bằng phẳng. Từ cuối dãy bồn cây, đi qua sân nhựa đến bồn cây trước tòa nhà. | Bước 4 · hướng qua sân tới bồn cây trước tòa nhà (đến từ E44) |
| Đến nơi | 4. Bạn đã đến bồn cây trước Tòa B. Hành lang cao hơn mặt sân, hãy quay mặt vào tòa nhà khi bước lên. | 6. Bạn đã đến bồn cây trước Tòa B. Hành lang cao hơn mặt sân. | — |

## Tòa C → Tòa I (N12 → N11)

Bản đồ: N12 → N11

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại bậc thang trước sảnh Tòa C. | 1. Bạn đang đứng tại bậc thang trước sảnh Tòa C. | — |
| E37 · N12 → N11 | 2. Tiếp tục, dọc theo khoảng sân phẳng phía trước tới sảnh có hàng ghế đá. Mặt sân chuyển tiếp bằng phẳng. | 2. Dừng lại và nhờ xác nhận hướng qua sân đến sảnh có ghế đá trước khi đi tiếp.<br>3. Mặt sân chuyển tiếp bằng phẳng. Đi qua sân đến sảnh có hàng ghế đá. | Bước 2 · hướng qua sân đến sảnh có ghế đá (đến từ điểm xuất phát) |
| Đến nơi | 3. Bạn đã đến cửa vào Tòa I, nhận biết bằng dãy ghế đá và hành lang phía trước. | 4. Bạn đã đến cửa vào Tòa I, nhận biết bằng dãy ghế đá và hành lang phía trước. | — |

## Tòa C → Tòa A (N12 → N13)

Bản đồ: N12 → N08 → N09 → N13

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại bậc thang trước sảnh Tòa C. | 1. Bạn đang đứng tại bậc thang trước sảnh Tòa C. | — |
| E44 · N12 → N08 | 2. Tiếp tục, dọc theo nhánh một chiều trước Tòa I đến cuối bồn cây trái. | 2. Dừng lại và nhờ xác nhận đầu nhánh một chiều trước Tòa I trước khi đi tiếp.<br>3. Theo nhánh một chiều trước Tòa I đến cuối dãy bồn cây. | Bước 2 · đầu nhánh một chiều trước Tòa I (đến từ điểm xuất phát) |
| E45 · N08 → N09 | 3. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây phải. | 4. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>5. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 4 · lối ngang sang dãy bồn cây đối diện (đến từ E44) |
| E10 · N09 → N13 | 4. Rẽ phải, dọc theo hàng cột chắn kim loại, đi thẳng tới cột chắn rồi rẽ phải giữ cột bên phải đến hành lang mái vòm. | 6. Dừng lại và nhờ xác nhận lối đến hàng cột chắn trước khi đi tiếp.<br>7. Mặt đường phẳng, chú ý xe máy đậu bên phải và cọc tiêu cảnh báo. Khi đã xác định được lối, đi tới hàng cột chắn kim loại.<br>8. Tới hàng cột, rẽ phải giữ cột bên phải đến hành lang mái vòm. | Bước 6 · lối đến hàng cột chắn (đến từ E45) |
| Đến nơi | 5. Bạn đã đến lối vào hành lang mái vòm Tòa A, có hàng cột chắn kim loại cạnh bãi xe. | 9. Bạn đã đến lối vào hành lang mái vòm Tòa A, có hàng cột chắn kim loại cạnh bãi xe. | — |

## Tòa C → Giảng đường 1 (N12 → N18)

Bản đồ: N12 → N08 → N09 → N19 → N18

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại bậc thang trước sảnh Tòa C. | 1. Bạn đang đứng tại bậc thang trước sảnh Tòa C. | — |
| E44 · N12 → N08 | 2. Tiếp tục, dọc theo nhánh một chiều trước Tòa I đến cuối bồn cây trái. | 2. Dừng lại và nhờ xác nhận đầu nhánh một chiều trước Tòa I trước khi đi tiếp.<br>3. Theo nhánh một chiều trước Tòa I đến cuối dãy bồn cây. | Bước 2 · đầu nhánh một chiều trước Tòa I (đến từ điểm xuất phát) |
| E45 · N08 → N09 | 3. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây phải. | 4. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>5. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 4 · lối ngang sang dãy bồn cây đối diện (đến từ E44) |
| E41 · N09 → N19 | 4. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà tới ngã rẽ lối ngang. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 6. Dừng lại và nhờ xác nhận nhánh vỉa hè dẫn đến lối ngang trước khi đi tiếp.<br>7. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường đến chỗ giao với lối ngang. | Bước 6 · nhánh vỉa hè dẫn đến lối ngang (đến từ E45) |
| E42 · N19 → N18 | 5. Tiếp tục, dọc theo lối đi ngang về phía tòa nhà Giảng đường 1. Lối đi ngang bằng phẳng. | 8. Dừng lại và nhờ xác nhận nhánh lối ngang dẫn về Giảng đường 1 trước khi đi tiếp.<br>9. Lối đi ngang bằng phẳng. Theo lối ngang đến Giảng đường 1. | Bước 8 · nhánh lối ngang dẫn về Giảng đường 1 (đến từ E41) |
| Đến nơi | 6. Bạn đã đến cuối lối đi ngang, ngay trước tòa nhà Giảng đường 1. | 10. Bạn đã đến cuối lối đi ngang, ngay trước tòa nhà Giảng đường 1. | — |

## Tòa A → Cổng phụ trái (N13 → N01)

Bản đồ: N13 → N09 → N08 → N04 → N03 → N01

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại lối vào hành lang Tòa A, quay lưng về bãi xe và đối diện hàng cột. | 1. Bạn đang ở lối vào hành lang Tòa A, cạnh hàng cột chắn và bãi xe. | — |
| E35 · N13 → N09 | 2. Tiếp tục, dọc theo hàng cột chắn kim loại rồi theo lối sân tới góc cuối dãy bồn cây. | 2. Dừng lại và nhờ xác nhận lối ra sân dọc hàng cột chắn trước khi đi tiếp.<br>3. Chú ý xe máy và cọc tiêu ở khu vực bãi xe. Men theo hàng cột chắn kim loại, rồi theo lối sân đến góc cuối dãy bồn cây. | Bước 2 · lối ra sân dọc hàng cột chắn (đến từ điểm xuất phát) |
| E46 · N09 → N08 | 3. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây trái. | 4. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>5. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 4 · lối ngang sang dãy bồn cây đối diện (đến từ E35) |
| E31 · N08 → N04 | 4. Tiếp tục, dọc theo dãy bồn cây dài ngoài sân cho đến hết bồn cây. Đường sân ngoài bằng phẳng. | 6. Dừng lại và nhờ xác nhận nhánh dọc dãy bồn cây ngoài sân trước khi đi tiếp.<br>7. Đường sân ngoài bằng phẳng. Men theo dãy bồn cây ngoài sân đến hết dãy. | Bước 6 · nhánh dọc dãy bồn cây ngoài sân (đến từ E46) |
| E28 · N04 → N03 | 5. Tiếp tục, dọc theo mép sân phẳng tới đoạn vỉa hè phía trước. Sân phẳng, chú ý xe máy qua lại. | 8. Sân phẳng, chú ý xe máy qua lại. Men theo mép sân đến vỉa hè. | — |
| E27 · N03 → N01 | 6. Tiếp tục, dọc theo vỉa hè ra phía Cổng phụ trái. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. | 9. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. Theo vỉa hè ra Cổng phụ trái. | — |
| Đến nơi | 7. Bạn đã đến Cổng phụ trái, nhận biết bằng trụ cổng trắng và thanh chắn tự động. | 10. Bạn đã đến Cổng phụ trái, nhận biết bằng trụ cổng trắng và thanh chắn tự động. | — |

## Tòa A → Cổng phụ phải (N13 → N02)

Bản đồ: N13 → N09 → N17 → N06 → N05 → N02

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại lối vào hành lang Tòa A, quay lưng về bãi xe và đối diện hàng cột. | 1. Bạn đang ở lối vào hành lang Tòa A, cạnh hàng cột chắn và bãi xe. | — |
| E35 · N13 → N09 | 2. Tiếp tục, dọc theo hàng cột chắn kim loại rồi theo lối sân tới góc cuối dãy bồn cây. | 2. Dừng lại và nhờ xác nhận lối ra sân dọc hàng cột chắn trước khi đi tiếp.<br>3. Chú ý xe máy và cọc tiêu ở khu vực bãi xe. Men theo hàng cột chắn kim loại, rồi theo lối sân đến góc cuối dãy bồn cây. | Bước 2 · lối ra sân dọc hàng cột chắn (đến từ điểm xuất phát) |
| E33 · N09 → N17 | 3. Tiếp tục, dọc theo dãy bồn cây cho đến khe hở giữa hai bồn cây. Mặt sân ngoài bằng phẳng. | 4. Dừng lại và nhờ xác nhận nhánh dọc dãy bồn cây dẫn đến khe hở trước khi đi tiếp.<br>5. Mặt sân ngoài bằng phẳng. Men theo dãy bồn cây đến khe hở giữa hai bồn. | Bước 4 · nhánh dọc dãy bồn cây dẫn đến khe hở (đến từ E35) |
| E38 · N17 → N06 | 4. Tiếp tục, dọc theo dãy bồn cây phía sân cho đến hết bồn cây. Mặt sân ngoài bằng phẳng. | 6. Mặt sân ngoài bằng phẳng. Theo dãy bồn cây phía sân đến hết dãy. | — |
| E30 · N06 → N05 | 5. Tiếp tục, dọc theo mép sân phẳng tới đoạn vỉa hè phía trước. Sân rộng, chú ý xe máy qua lại. | 7. Sân rộng, chú ý xe máy qua lại. Men theo mép sân đến vỉa hè. | — |
| E29 · N05 → N02 | 6. Tiếp tục, dọc theo vỉa hè ra phía Cổng phụ phải. Vỉa hè có gờ bó bê tông. | 8. Vỉa hè có gờ bó bê tông. Theo vỉa hè ra Cổng phụ phải. | — |
| Đến nơi | 7. Bạn đã đến Cổng phụ phải, nhận biết bằng trụ cổng trắng có đèn cầu và gờ tường. | 9. Bạn đã đến Cổng phụ phải, nhận biết bằng trụ cổng trắng có đèn cầu và gờ tường. | — |

## Tòa A → Tòa B (N13 → N10)

Bản đồ: N13 → N07 → N10

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại lối vào hành lang Tòa A, quay lưng về bãi xe và đối diện hàng cột. | 1. Bạn đang ở lối vào hành lang Tòa A, cạnh hàng cột chắn và bãi xe. | — |
| E24 · N13 → N07 | 2. Đi thẳng, dọc theo lối sân phẳng từ hành lang tới bệ cột cờ giữa sân. Mặt sân thoáng phẳng. | 2. Dừng lại và nhờ xác nhận hướng qua sân đến bệ cột cờ trước khi đi tiếp.<br>3. Mặt sân thoáng phẳng. Từ hành lang, đi qua sân đến bệ cột cờ. | Bước 2 · hướng qua sân đến bệ cột cờ (đến từ điểm xuất phát) |
| E21 · N07 → N10 | 3. Đi thẳng, dọc theo lối sân phẳng từ bệ cột cờ tới bồn cây trước tòa nhà phía trước. Mặt sân thoáng phẳng. | 4. Dừng lại và nhờ xác nhận hướng qua sân đến bồn cây trước khi đi tiếp.<br>5. Mặt sân thoáng phẳng. Từ bệ cột cờ, đi qua sân tới bồn cây trước tòa nhà. | Bước 4 · hướng qua sân đến bồn cây (đến từ E24) |
| Đến nơi | 4. Bạn đã đến bồn cây trước Tòa B. Hành lang cao hơn mặt sân, hãy quay mặt vào tòa nhà khi bước lên. | 6. Bạn đã đến bồn cây trước Tòa B. Hành lang cao hơn mặt sân. | — |

## Tòa A → Tòa I (N13 → N11)

Bản đồ: N13 → N09 → N08 → N11

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại lối vào hành lang Tòa A, quay lưng về bãi xe và đối diện hàng cột. | 1. Bạn đang ở lối vào hành lang Tòa A, cạnh hàng cột chắn và bãi xe. | — |
| E35 · N13 → N09 | 2. Tiếp tục, dọc theo hàng cột chắn kim loại rồi theo lối sân tới góc cuối dãy bồn cây. | 2. Dừng lại và nhờ xác nhận lối ra sân dọc hàng cột chắn trước khi đi tiếp.<br>3. Chú ý xe máy và cọc tiêu ở khu vực bãi xe. Men theo hàng cột chắn kim loại, rồi theo lối sân đến góc cuối dãy bồn cây. | Bước 2 · lối ra sân dọc hàng cột chắn (đến từ điểm xuất phát) |
| E46 · N09 → N08 | 3. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây trái. | 4. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>5. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 4 · lối ngang sang dãy bồn cây đối diện (đến từ E35) |
| E13 · N08 → N11 | 4. Rẽ phải, dọc theo vỉa hè có ghế đá bên trái đến sảnh phía trước. Cuối bồn cây dùng gậy dò vỉa hè bên phải. | 6. Dừng lại và nhờ xác nhận lối lên vỉa hè có ghế đá trước khi đi tiếp.<br>7. Ở cuối bồn cây, dùng gậy dò mép vỉa hè. Khi đã xác định được vỉa hè dẫn đến sảnh, đi theo vỉa hè đó.<br>8. Dãy ghế đá ở bên trái theo chiều đi đến sảnh. | Bước 6 · lối lên vỉa hè có ghế đá (đến từ E46) |
| Đến nơi | 5. Bạn đã đến cửa vào Tòa I, nhận biết bằng dãy ghế đá và hành lang phía trước. | 9. Bạn đã đến cửa vào Tòa I, nhận biết bằng dãy ghế đá và hành lang phía trước. | — |

## Tòa A → Tòa C (N13 → N12)

Bản đồ: N13 → N09 → N08 → N11 → N12

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại lối vào hành lang Tòa A, quay lưng về bãi xe và đối diện hàng cột. | 1. Bạn đang ở lối vào hành lang Tòa A, cạnh hàng cột chắn và bãi xe. | — |
| E35 · N13 → N09 | 2. Tiếp tục, dọc theo hàng cột chắn kim loại rồi theo lối sân tới góc cuối dãy bồn cây. | 2. Dừng lại và nhờ xác nhận lối ra sân dọc hàng cột chắn trước khi đi tiếp.<br>3. Chú ý xe máy và cọc tiêu ở khu vực bãi xe. Men theo hàng cột chắn kim loại, rồi theo lối sân đến góc cuối dãy bồn cây. | Bước 2 · lối ra sân dọc hàng cột chắn (đến từ điểm xuất phát) |
| E46 · N09 → N08 | 3. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây trái. | 4. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>5. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 4 · lối ngang sang dãy bồn cây đối diện (đến từ E35) |
| E13 · N08 → N11 | 4. Rẽ phải, dọc theo vỉa hè có ghế đá bên trái đến sảnh phía trước. Cuối bồn cây dùng gậy dò vỉa hè bên phải. | 6. Dừng lại và nhờ xác nhận lối lên vỉa hè có ghế đá trước khi đi tiếp.<br>7. Ở cuối bồn cây, dùng gậy dò mép vỉa hè. Khi đã xác định được vỉa hè dẫn đến sảnh, đi theo vỉa hè đó.<br>8. Dãy ghế đá ở bên trái theo chiều đi đến sảnh. | Bước 6 · lối lên vỉa hè có ghế đá (đến từ E46) |
| E14 · N11 → N12 | 5. Đi thẳng, dọc theo khoảng sân phẳng phía trước tới bậc thang hành lang Tòa C. Mặt sân chuyển tiếp bằng phẳng. | 9. Dừng lại và nhờ xác nhận hướng qua sân đến bậc thang trước khi đi tiếp.<br>10. Mặt sân chuyển tiếp bằng phẳng. Đi qua sân đến chân bậc thang trước hành lang Tòa C. | Bước 9 · hướng qua sân đến bậc thang (đến từ E13) |
| Đến nơi | 6. Bạn đã đến cửa hành lang Tòa C, bậc thang lên sảnh nằm ngay phía trước. | 11. Bạn đã đến cửa hành lang Tòa C, bậc thang lên sảnh nằm ngay phía trước. | — |

## Tòa A → Giảng đường 1 (N13 → N18)

Bản đồ: N13 → N09 → N19 → N18

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang đứng tại lối vào hành lang Tòa A, quay lưng về bãi xe và đối diện hàng cột. | 1. Bạn đang ở lối vào hành lang Tòa A, cạnh hàng cột chắn và bãi xe. | — |
| E35 · N13 → N09 | 2. Tiếp tục, dọc theo hàng cột chắn kim loại rồi theo lối sân tới góc cuối dãy bồn cây. | 2. Dừng lại và nhờ xác nhận lối ra sân dọc hàng cột chắn trước khi đi tiếp.<br>3. Chú ý xe máy và cọc tiêu ở khu vực bãi xe. Men theo hàng cột chắn kim loại, rồi theo lối sân đến góc cuối dãy bồn cây. | Bước 2 · lối ra sân dọc hàng cột chắn (đến từ điểm xuất phát) |
| E41 · N09 → N19 | 3. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà tới ngã rẽ lối ngang. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 4. Dừng lại và nhờ xác nhận nhánh vỉa hè dẫn đến lối ngang trước khi đi tiếp.<br>5. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường đến chỗ giao với lối ngang. | Bước 4 · nhánh vỉa hè dẫn đến lối ngang (đến từ E35) |
| E42 · N19 → N18 | 4. Tiếp tục, dọc theo lối đi ngang về phía tòa nhà Giảng đường 1. Lối đi ngang bằng phẳng. | 6. Dừng lại và nhờ xác nhận nhánh lối ngang dẫn về Giảng đường 1 trước khi đi tiếp.<br>7. Lối đi ngang bằng phẳng. Theo lối ngang đến Giảng đường 1. | Bước 6 · nhánh lối ngang dẫn về Giảng đường 1 (đến từ E41) |
| Đến nơi | 5. Bạn đã đến cuối lối đi ngang, ngay trước tòa nhà Giảng đường 1. | 8. Bạn đã đến cuối lối đi ngang, ngay trước tòa nhà Giảng đường 1. | — |

## Giảng đường 1 → Cổng phụ trái (N18 → N01)

Bản đồ: N18 → N19 → N09 → N08 → N04 → N03 → N01

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang ở cuối lối đi ngang, ngay trước Giảng đường 1. | 1. Bạn đang ở cuối lối đi ngang, ngay trước Giảng đường 1. | — |
| E43 · N18 → N19 | 2. Tiếp tục, dọc theo lối đi ngang từ tòa nhà ra giao điểm với vỉa hè. Lối đi ngang bằng phẳng. | 2. Dừng lại và nhờ xác nhận đầu lối ngang dẫn ra vỉa hè trước khi đi tiếp.<br>3. Lối đi ngang bằng phẳng. Từ Giảng đường 1, theo lối ngang ra chỗ giao với vỉa hè. | Bước 2 · đầu lối ngang dẫn ra vỉa hè (đến từ điểm xuất phát) |
| E40 · N19 → N09 | 3. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà cho đến cuối dãy bồn cây. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 4. Dừng lại và nhờ xác nhận chiều vỉa hè dẫn tới cuối dãy bồn cây trước khi đi tiếp.<br>5. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường đến cuối dãy bồn cây. | Bước 4 · chiều vỉa hè dẫn tới cuối dãy bồn cây (đến từ E43) |
| E46 · N09 → N08 | 4. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây trái. | 6. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>7. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 6 · lối ngang sang dãy bồn cây đối diện (đến từ E40) |
| E31 · N08 → N04 | 5. Tiếp tục, dọc theo dãy bồn cây dài ngoài sân cho đến hết bồn cây. Đường sân ngoài bằng phẳng. | 8. Dừng lại và nhờ xác nhận nhánh dọc dãy bồn cây ngoài sân trước khi đi tiếp.<br>9. Đường sân ngoài bằng phẳng. Men theo dãy bồn cây ngoài sân đến hết dãy. | Bước 8 · nhánh dọc dãy bồn cây ngoài sân (đến từ E46) |
| E28 · N04 → N03 | 6. Tiếp tục, dọc theo mép sân phẳng tới đoạn vỉa hè phía trước. Sân phẳng, chú ý xe máy qua lại. | 10. Sân phẳng, chú ý xe máy qua lại. Men theo mép sân đến vỉa hè. | — |
| E27 · N03 → N01 | 7. Tiếp tục, dọc theo vỉa hè ra phía Cổng phụ trái. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. | 11. Vỉa hè có gờ bê tông cao khoảng 15 đến 20 xăng ti mét. Theo vỉa hè ra Cổng phụ trái. | — |
| Đến nơi | 8. Bạn đã đến Cổng phụ trái, nhận biết bằng trụ cổng trắng và thanh chắn tự động. | 12. Bạn đã đến Cổng phụ trái, nhận biết bằng trụ cổng trắng và thanh chắn tự động. | — |

## Giảng đường 1 → Cổng phụ phải (N18 → N02)

Bản đồ: N18 → N19 → N06 → N05 → N02

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang ở cuối lối đi ngang, ngay trước Giảng đường 1. | 1. Bạn đang ở cuối lối đi ngang, ngay trước Giảng đường 1. | — |
| E43 · N18 → N19 | 2. Tiếp tục, dọc theo lối đi ngang từ tòa nhà ra giao điểm với vỉa hè. Lối đi ngang bằng phẳng. | 2. Dừng lại và nhờ xác nhận đầu lối ngang dẫn ra vỉa hè trước khi đi tiếp.<br>3. Lối đi ngang bằng phẳng. Từ Giảng đường 1, theo lối ngang ra chỗ giao với vỉa hè. | Bước 2 · đầu lối ngang dẫn ra vỉa hè (đến từ điểm xuất phát) |
| E34 · N19 → N06 | 3. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà cho đến hết dãy bồn cây. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 4. Dừng lại và nhờ xác nhận chiều vỉa hè dẫn về phía cổng trước khi đi tiếp.<br>5. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Theo vỉa hè sát tường đến hết dãy bồn cây. | Bước 4 · chiều vỉa hè dẫn về phía cổng (đến từ E43) |
| E30 · N06 → N05 | 4. Tiếp tục, dọc theo mép sân phẳng tới đoạn vỉa hè phía trước. Sân rộng, chú ý xe máy qua lại. | 6. Sân rộng, chú ý xe máy qua lại. Men theo mép sân đến vỉa hè. | — |
| E29 · N05 → N02 | 5. Tiếp tục, dọc theo vỉa hè ra phía Cổng phụ phải. Vỉa hè có gờ bó bê tông. | 7. Vỉa hè có gờ bó bê tông. Theo vỉa hè ra Cổng phụ phải. | — |
| Đến nơi | 6. Bạn đã đến Cổng phụ phải, nhận biết bằng trụ cổng trắng có đèn cầu và gờ tường. | 8. Bạn đã đến Cổng phụ phải, nhận biết bằng trụ cổng trắng có đèn cầu và gờ tường. | — |

## Giảng đường 1 → Tòa B (N18 → N10)

Bản đồ: N18 → N19 → N09 → N08 → N10

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang ở cuối lối đi ngang, ngay trước Giảng đường 1. | 1. Bạn đang ở cuối lối đi ngang, ngay trước Giảng đường 1. | — |
| E43 · N18 → N19 | 2. Tiếp tục, dọc theo lối đi ngang từ tòa nhà ra giao điểm với vỉa hè. Lối đi ngang bằng phẳng. | 2. Dừng lại và nhờ xác nhận đầu lối ngang dẫn ra vỉa hè trước khi đi tiếp.<br>3. Lối đi ngang bằng phẳng. Từ Giảng đường 1, theo lối ngang ra chỗ giao với vỉa hè. | Bước 2 · đầu lối ngang dẫn ra vỉa hè (đến từ điểm xuất phát) |
| E40 · N19 → N09 | 3. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà cho đến cuối dãy bồn cây. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 4. Dừng lại và nhờ xác nhận chiều vỉa hè dẫn tới cuối dãy bồn cây trước khi đi tiếp.<br>5. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường đến cuối dãy bồn cây. | Bước 4 · chiều vỉa hè dẫn tới cuối dãy bồn cây (đến từ E43) |
| E46 · N09 → N08 | 4. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây trái. | 6. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>7. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 6 · lối ngang sang dãy bồn cây đối diện (đến từ E40) |
| E09 · N08 → N10 | 5. Đi thẳng, dọc theo khoảng sân nhựa phẳng từ cuối dãy bồn cây sang bồn cây phía trước. Mặt sân nhựa bằng phẳng. | 8. Dừng lại và nhờ xác nhận hướng qua sân tới bồn cây trước tòa nhà trước khi đi tiếp.<br>9. Mặt sân nhựa bằng phẳng. Từ cuối dãy bồn cây, đi qua sân nhựa đến bồn cây trước tòa nhà. | Bước 8 · hướng qua sân tới bồn cây trước tòa nhà (đến từ E46) |
| Đến nơi | 6. Bạn đã đến bồn cây trước Tòa B. Hành lang cao hơn mặt sân, hãy quay mặt vào tòa nhà khi bước lên. | 10. Bạn đã đến bồn cây trước Tòa B. Hành lang cao hơn mặt sân. | — |

## Giảng đường 1 → Tòa I (N18 → N11)

Bản đồ: N18 → N19 → N09 → N08 → N11

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang ở cuối lối đi ngang, ngay trước Giảng đường 1. | 1. Bạn đang ở cuối lối đi ngang, ngay trước Giảng đường 1. | — |
| E43 · N18 → N19 | 2. Tiếp tục, dọc theo lối đi ngang từ tòa nhà ra giao điểm với vỉa hè. Lối đi ngang bằng phẳng. | 2. Dừng lại và nhờ xác nhận đầu lối ngang dẫn ra vỉa hè trước khi đi tiếp.<br>3. Lối đi ngang bằng phẳng. Từ Giảng đường 1, theo lối ngang ra chỗ giao với vỉa hè. | Bước 2 · đầu lối ngang dẫn ra vỉa hè (đến từ điểm xuất phát) |
| E40 · N19 → N09 | 3. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà cho đến cuối dãy bồn cây. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 4. Dừng lại và nhờ xác nhận chiều vỉa hè dẫn tới cuối dãy bồn cây trước khi đi tiếp.<br>5. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường đến cuối dãy bồn cây. | Bước 4 · chiều vỉa hè dẫn tới cuối dãy bồn cây (đến từ E43) |
| E46 · N09 → N08 | 4. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây trái. | 6. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>7. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 6 · lối ngang sang dãy bồn cây đối diện (đến từ E40) |
| E13 · N08 → N11 | 5. Rẽ phải, dọc theo vỉa hè có ghế đá bên trái đến sảnh phía trước. Cuối bồn cây dùng gậy dò vỉa hè bên phải. | 8. Dừng lại và nhờ xác nhận lối lên vỉa hè có ghế đá trước khi đi tiếp.<br>9. Ở cuối bồn cây, dùng gậy dò mép vỉa hè. Khi đã xác định được vỉa hè dẫn đến sảnh, đi theo vỉa hè đó.<br>10. Dãy ghế đá ở bên trái theo chiều đi đến sảnh. | Bước 8 · lối lên vỉa hè có ghế đá (đến từ E46) |
| Đến nơi | 6. Bạn đã đến cửa vào Tòa I, nhận biết bằng dãy ghế đá và hành lang phía trước. | 11. Bạn đã đến cửa vào Tòa I, nhận biết bằng dãy ghế đá và hành lang phía trước. | — |

## Giảng đường 1 → Tòa C (N18 → N12)

Bản đồ: N18 → N19 → N09 → N08 → N11 → N12

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang ở cuối lối đi ngang, ngay trước Giảng đường 1. | 1. Bạn đang ở cuối lối đi ngang, ngay trước Giảng đường 1. | — |
| E43 · N18 → N19 | 2. Tiếp tục, dọc theo lối đi ngang từ tòa nhà ra giao điểm với vỉa hè. Lối đi ngang bằng phẳng. | 2. Dừng lại và nhờ xác nhận đầu lối ngang dẫn ra vỉa hè trước khi đi tiếp.<br>3. Lối đi ngang bằng phẳng. Từ Giảng đường 1, theo lối ngang ra chỗ giao với vỉa hè. | Bước 2 · đầu lối ngang dẫn ra vỉa hè (đến từ điểm xuất phát) |
| E40 · N19 → N09 | 3. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà cho đến cuối dãy bồn cây. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 4. Dừng lại và nhờ xác nhận chiều vỉa hè dẫn tới cuối dãy bồn cây trước khi đi tiếp.<br>5. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường đến cuối dãy bồn cây. | Bước 4 · chiều vỉa hè dẫn tới cuối dãy bồn cây (đến từ E43) |
| E46 · N09 → N08 | 4. Tiếp tục, dọc theo lối ngang giữa hai bồn cây đến cuối bồn cây trái. | 6. Dừng lại và nhờ xác nhận lối ngang sang dãy bồn cây đối diện trước khi đi tiếp.<br>7. Theo lối ngang sang đầu bên kia của lối, tại cuối dãy bồn cây đối diện. | Bước 6 · lối ngang sang dãy bồn cây đối diện (đến từ E40) |
| E13 · N08 → N11 | 5. Rẽ phải, dọc theo vỉa hè có ghế đá bên trái đến sảnh phía trước. Cuối bồn cây dùng gậy dò vỉa hè bên phải. | 8. Dừng lại và nhờ xác nhận lối lên vỉa hè có ghế đá trước khi đi tiếp.<br>9. Ở cuối bồn cây, dùng gậy dò mép vỉa hè. Khi đã xác định được vỉa hè dẫn đến sảnh, đi theo vỉa hè đó.<br>10. Dãy ghế đá ở bên trái theo chiều đi đến sảnh. | Bước 8 · lối lên vỉa hè có ghế đá (đến từ E46) |
| E14 · N11 → N12 | 6. Đi thẳng, dọc theo khoảng sân phẳng phía trước tới bậc thang hành lang Tòa C. Mặt sân chuyển tiếp bằng phẳng. | 11. Dừng lại và nhờ xác nhận hướng qua sân đến bậc thang trước khi đi tiếp.<br>12. Mặt sân chuyển tiếp bằng phẳng. Đi qua sân đến chân bậc thang trước hành lang Tòa C. | Bước 11 · hướng qua sân đến bậc thang (đến từ E13) |
| Đến nơi | 7. Bạn đã đến cửa hành lang Tòa C, bậc thang lên sảnh nằm ngay phía trước. | 13. Bạn đã đến cửa hành lang Tòa C, bậc thang lên sảnh nằm ngay phía trước. | — |

## Giảng đường 1 → Tòa A (N18 → N13)

Bản đồ: N18 → N19 → N09 → N13

| Đoạn theo chiều đi | Trước | Sau | Cần khảo sát |
|---|---|---|---|
| Xuất phát | 1. Bạn đang ở cuối lối đi ngang, ngay trước Giảng đường 1. | 1. Bạn đang ở cuối lối đi ngang, ngay trước Giảng đường 1. | — |
| E43 · N18 → N19 | 2. Tiếp tục, dọc theo lối đi ngang từ tòa nhà ra giao điểm với vỉa hè. Lối đi ngang bằng phẳng. | 2. Dừng lại và nhờ xác nhận đầu lối ngang dẫn ra vỉa hè trước khi đi tiếp.<br>3. Lối đi ngang bằng phẳng. Từ Giảng đường 1, theo lối ngang ra chỗ giao với vỉa hè. | Bước 2 · đầu lối ngang dẫn ra vỉa hè (đến từ điểm xuất phát) |
| E40 · N19 → N09 | 3. Tiếp tục, dọc theo vỉa hè sát tường tòa nhà cho đến cuối dãy bồn cây. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. | 4. Dừng lại và nhờ xác nhận chiều vỉa hè dẫn tới cuối dãy bồn cây trước khi đi tiếp.<br>5. Vỉa hè cao 15 đến 20 xăng ti mét, không có lối dốc. Men theo vỉa hè sát tường đến cuối dãy bồn cây. | Bước 4 · chiều vỉa hè dẫn tới cuối dãy bồn cây (đến từ E43) |
| E10 · N09 → N13 | 4. Rẽ phải, dọc theo hàng cột chắn kim loại, đi thẳng tới cột chắn rồi rẽ phải giữ cột bên phải đến hành lang mái vòm. | 6. Dừng lại và nhờ xác nhận lối đến hàng cột chắn trước khi đi tiếp.<br>7. Mặt đường phẳng, chú ý xe máy đậu bên phải và cọc tiêu cảnh báo. Khi đã xác định được lối, đi tới hàng cột chắn kim loại.<br>8. Tới hàng cột, rẽ phải giữ cột bên phải đến hành lang mái vòm. | Bước 6 · lối đến hàng cột chắn (đến từ E40) |
| Đến nơi | 5. Bạn đã đến lối vào hành lang mái vòm Tòa A, có hàng cột chắn kim loại cạnh bãi xe. | 9. Bạn đã đến lối vào hành lang mái vòm Tòa A, có hàng cột chắn kim loại cạnh bãi xe. | — |
