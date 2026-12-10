# Third party OCR engine

This module vendors the Apache-2.0 licensed PaddleOCR Android SDK from PaddlePaddle.
The source revision is recorded in UPSTREAM.json and each model file is pinned and
hashed in MODEL_MANIFEST.json. The original copyright notices are preserved.

Local modifications: Gradle adapted to the existing AGP 9 project, Java 11 target,
ONNX Runtime 1.24.3, official OpenCV 4.13.0; models PP-OCRv6 small bundled locally.
The project integration, Vietnamese document parsing, review workflow and tests
live in the app module and are separate from the upstream OCR SDK.

Upstream: https://github.com/PaddlePaddle/PaddleOCR
License: see LICENSE in this directory.

The models are pretrained by PaddlePaddle, not trained by the student project.
Model confidence is not a guarantee that names or money values are correct.
