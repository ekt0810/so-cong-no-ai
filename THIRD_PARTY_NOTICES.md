# Nguồn và giấy phép bên thứ ba

## PaddleOCR

SDK Android Apache 2.0, giữ nguyên copyright, LICENSE, UPSTREAM.json và MODEL_MANIFEST.json trong ocr-engine.
Mô hình PP-OCRv6 small detection/recognition do PaddlePaddle huấn luyện.
https://github.com/PaddlePaddle/PaddleOCR
https://huggingface.co/PaddlePaddle/PP-OCRv6_small_det_onnx
https://huggingface.co/PaddlePaddle/PP-OCRv6_small_rec_onnx
Gradle tích hợp dùng ONNX Runtime 1.24.3 (MIT) và OpenCV 4.13.0 (Apache 2.0).

## VietOCR tiếng Việt

Kiến trúc gốc: pbcquoc/vietocr, Apache 2.0.
https://github.com/pbcquoc/vietocr
Bản tinh chỉnh chữ viết tay: vudang449/vietocr-vietnamese-handwriting, model card khai báo Apache 2.0.
https://huggingface.co/vudang449/vietocr-vietnamese-handwriting
Revision: f1973b930f907c378f6e3152ce9d8658724b228a.
Trọng số encoder/decoder ONNX fp16, vocab, README gốc, LICENSE và SHA256 được lưu trong
app/src/main/assets/models/vietocr. Không tải hoặc chạy checkpoint pickle từ nguồn ngoài.
Dự án chỉ tích hợp trọng số; không tuyên bố tự huấn luyện mô hình này.

## Ảnh chữ viết tay kiểm tra

Nguồn: brianhuster/VietnameseOCRdataset, revision d880f9dbd58306a2c616b0644bebfe301304bd69.
https://huggingface.co/datasets/brianhuster/VietnameseOCRdataset
Dataset card khai báo Apache 2.0. Dùng các hàng 0, 4, 5, 6 của split train/default.
Ảnh giữ nguyên trong androidTest/assets; hàng 0 cũng nằm trong main/assets/samples
để demo trực tiếp. Nhãn đọc thủ công từ ảnh; đây là dữ liệu kiểm tra tích hợp nhỏ,
không phải tập đánh giá độc lập. Chưa xác định có trùng dữ liệu huấn luyện của OCR hay không.
Hai dòng ghép thành trang trong kiểm thử để kiểm tra phát hiện/ghép dòng; không phải sổ nợ thật.

## Các thư viện khác

ML Kit Text Recognition: Google ML Kit Terms of Service; dùng gói bundled trên Android.
https://developers.google.com/ml-kit/terms
ZXing 3.5.3: Apache 2.0. https://github.com/zxing/zxing
AndroidX/Jetpack Compose: Apache 2.0. https://android.googlesource.com/platform/frameworks/support/
Danh mục ngân hàng: https://api.vietqr.io/v2/banks (snapshot ngày 11/11/2026).
