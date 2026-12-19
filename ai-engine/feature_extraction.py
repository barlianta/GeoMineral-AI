
"""
GeoMineral AI
Feature Extraction Module

Extract visual characteristics from hand specimens.
Features are descriptive, not definitive mineral identification.
"""

import cv2
import numpy as np


class GeoMineralFeatureExtractor:

    def extract(self, image):

        if image is None or image.size == 0:
            raise ValueError("Invalid input image")

        # Color conversion
        rgb = cv2.cvtColor(
            image, cv2.COLOR_BGR2RGB
        )

        hsv = cv2.cvtColor(
            image, cv2.COLOR_BGR2HSV
        )

        gray = cv2.cvtColor(
            image, cv2.COLOR_BGR2GRAY
        )

        # RGB color statistics
        rgb_features = {}

        for i, channel in enumerate(
            ["red", "green", "blue"]
        ):

            rgb_features[channel] = {
                "mean": round(
                    float(np.mean(rgb[:, :, i])), 2
                ),
                "std": round(
                    float(np.std(rgb[:, :, i])), 2
                )
            }

        # HSV statistics
        hsv_features = {
            "hue_mean": round(
                float(np.mean(hsv[:, :, 0])), 2
            ),
            "saturation_mean": round(
                float(np.mean(hsv[:, :, 1])), 2
            ),
            "value_mean": round(
                float(np.mean(hsv[:, :, 2])), 2
            )
        }

        # Texture characteristics
        texture_features = {
            "gray_mean": round(
                float(np.mean(gray)), 2
            ),
            "gray_std": round(
                float(np.std(gray)), 2
            ),
            "contrast": round(
                float(np.max(gray) - np.min(gray)), 2
            )
        }

        # Edge detection
        edges = cv2.Canny(
            gray, 100, 200
        )

        edge_density = (
            np.count_nonzero(edges) / edges.size
        )

        # Sharpness
        sharpness = cv2.Laplacian(
            gray, cv2.CV_64F
        ).var()

        return {
            "color": rgb_features,
            "hsv": hsv_features,
            "texture": texture_features,
            "edge_density": round(
                float(edge_density), 4
            ),
            "sharpness": round(
                float(sharpness), 2
            )
        }


if __name__ == "__main__":

    extractor = GeoMineralFeatureExtractor()

    print("GeoMineral AI Feature Extraction")
    print("Feature extractor initialized.")
