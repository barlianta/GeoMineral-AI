
"""
GeoMineral AI
Mineral Classification Module

Loads a trained image classification model
and returns ranked mineral predictions.
"""

from pathlib import Path

import torch
import torch.nn as nn
from torchvision import models


class MineralClassifier:

    def __init__(
        self,
        model_path=None,
        num_classes=10,
        class_names=None
    ):

        self.device = torch.device(
            "cuda" if torch.cuda.is_available()
            else "cpu"
        )

        self.class_names = class_names or []

        self.model = models.mobilenet_v3_small(
            weights=None
        )

        input_features = (
            self.model.classifier[3].in_features
        )

        self.model.classifier[3] = nn.Linear(
            input_features,
            num_classes
        )

        self.model.to(self.device)

        self.loaded = False

        if model_path:
            self.load_model(model_path)

    def load_model(self, model_path):

        path = Path(model_path)

        if not path.exists():
            raise FileNotFoundError(
                f"Model not found: {model_path}"
            )

        checkpoint = torch.load(
            path,
            map_location=self.device,
            weights_only=True
        )

        self.model.load_state_dict(checkpoint)

        self.model.eval()
        self.loaded = True

    def predict(self, image_tensor, top_k=3):

        if not self.loaded:
            raise RuntimeError(
                "AI model has not been trained or loaded."
            )

        image_tensor = image_tensor.to(self.device)

        with torch.no_grad():

            outputs = self.model(image_tensor)

            probabilities = torch.softmax(
                outputs, dim=1
            )

            scores, indices = torch.topk(
                probabilities,
                min(top_k, len(self.class_names)),
                dim=1
            )

        results = []

        for score, index in zip(
            scores[0], indices[0]
        ):

            class_index = index.item()

            results.append({
                "mineral": self.class_names[class_index],
                "confidence": round(
                    score.item() * 100, 2
                )
            })

        return results
