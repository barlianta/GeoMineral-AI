
"""
GeoMineral AI
Image Preprocessing Module

Initial image quality assessment and preprocessing
for hand specimen mineral and rock photographs.
"""

from pathlib import Path

import cv2
import numpy as np


class GeoMineralImageProcessor:

    def __init__(self, target_size=(224, 224)):
        self.target_size = target_size

    def load_image(self, image_path):
        """Load image from file."""

        path = Path(image_path)

        if not path.exists():
            raise FileNotFoundError(
                f"Image not found: {image_path}"
            )

        image = cv2.imread(str(path))

        if image is None:
            raise ValueError(
                "Unable to read image file."
            )

        return image

    def assess_quality(self, image):
        """Assess basic technical image quality."""

        height, width = image.shape[:2]

        gray = cv2.cvtColor(
            image, cv2.COLOR_BGR2GRAY
        )

        brightness = float(np.mean(gray))

        sharpness = float(
            cv2.Laplacian(
                gray, cv2.CV_64F
            ).var()
        )

        return {
            "width": width,
            "height": height,
            "brightness": round(brightness, 2),
            "sharpness": round(sharpness, 2),
            "resolution_ok": (
                width >= 224 and height >= 224
            ),
            "image_readable": True
        }

    def preprocess(self, image):
        """Prepare image for AI inference."""

        resized = cv2.resize(
            image,
            self.target_size,
            interpolation=cv2.INTER_AREA
        )

        rgb = cv2.cvtColor(
            resized, cv2.COLOR_BGR2RGB
        )

        normalized = rgb.astype(
            np.float32
        ) / 255.0

        return normalized

    def analyze(self, image_path):
        """Run complete preprocessing pipeline."""

        image = self.load_image(image_path)

        quality = self.assess_quality(image)

        processed = self.preprocess(image)

        return {
            "quality": quality,
            "processed_image": processed
        }


if __name__ == "__main__":

    processor = GeoMineralImageProcessor()

    print("GeoMineral AI Image Processor")
    print("Module initialized successfully.")
