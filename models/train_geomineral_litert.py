"""
GeoMineral AI — PyTorch -> LiteRT (.tflite) Training Script
===========================================================
Melatih model klasifikasi 15 kelas batuan (MobileNetV3-Small) dari folder dataset
hasil export ZIP aplikasi Android GeoMineral AI (images/<kelas_batuan>/*.jpg)
atau gabungan dataset referensi (Mindat, RRUFF, USGS, Natural History Museum).

Cara pakai:
1. Ekstrak GeoMineral_Dataset_Verified_*.zip ke folder ./dataset/
2. Install dependensi:
   pip install torch torchvision ai-edge-torch pillow
3. Jalankan:
   python train_geomineral_litert.py --data_dir ./dataset/images --epochs 15
4. Salin output `geomineral_model.tflite` ke:
   app/src/main/assets/geomineral_model.tflite
   lalu build ulang APK (`gradlew assembleDebug`).
"""

import argparse
from pathlib import Path
import torch
import torch.nn as nn
from torch.utils.data import DataLoader
from torchvision import datasets, models, transforms

# Urutan 37 kelas batuan HARUS sama dengan GeologicalKnowledgeDatabase.rocks di Android!
ROCK_CLASSES = [
    # 14 Batuan Beku
    "granit", "pegmatit", "sienit", "diorit", "gabro", "peridotit",
    "riolit", "dasit", "andesit", "basalt", "obsidian", "pumis", "skoria", "tuf",
    # 12 Batuan Sedimen
    "konglomerat", "breksi", "batupasir", "arkosa", "batulanau", "batulempung",
    "serpih", "batugamping", "dolostone", "rijang", "batubara", "travertin",
    # 11 Batuan Metamorf
    "sabak", "filit", "sekis", "gneiss", "migmatit", "marmer",
    "kuarsit", "hornfels", "amfibolit", "serpentinit", "skarn",
]


def main():
    parser = argparse.ArgumentParser(description="Train GeoMineral AI Rock Classifier (PyTorch -> LiteRT)")
    parser.add_argument("--data_dir", type=str, required=True, help="Folder berisi subfolder per kelas batuan")
    parser.add_argument("--epochs", type=int, default=15)
    parser.add_argument("--batch_size", type=int, default=16)
    parser.add_argument("--lr", type=float, default=3e-4)
    parser.add_argument("--out", type=str, default="geomineral_model.tflite")
    args = parser.parse_args()

    device = torch.device("cuda" if torch.cuda.is_available() else "cpu")

    train_tf = transforms.Compose([
        transforms.Resize((224, 224)),
        transforms.RandomHorizontalFlip(),
        transforms.RandomRotation(15),
        transforms.ColorJitter(brightness=0.15, contrast=0.15, saturation=0.1),
        transforms.ToTensor(),
    ])

    dataset = datasets.ImageFolder(args.data_dir, transform=train_tf)
    loader = DataLoader(dataset, batch_size=args.batch_size, shuffle=True)
    print(f"Loaded {len(dataset)} images across classes: {dataset.classes}")

    model = models.mobilenet_v3_small(weights=models.MobileNet_V3_Small_Weights.DEFAULT)
    model.classifier[3] = nn.Linear(model.classifier[3].in_features, len(ROCK_CLASSES))
    model = model.to(device)

    criterion = nn.CrossEntropyLoss()
    optimizer = torch.optim.AdamW(model.parameters(), lr=args.lr)

    # Map ImageFolder class index -> canonical ROCK_CLASSES index
    idx_map = {}
    for folder_name, folder_idx in dataset.class_to_idx.items():
        key = folder_name.lower().strip()
        if key in ROCK_CLASSES:
            idx_map[folder_idx] = ROCK_CLASSES.index(key)

    model.train()
    for epoch in range(1, args.epochs + 1):
        running_loss = 0.0
        for imgs, targets in loader:
            mapped = torch.tensor([idx_map.get(int(t), 0) for t in targets], dtype=torch.long)
            imgs, mapped = imgs.to(device), mapped.to(device)
            optimizer.zero_grad()
            logits = model(imgs)
            loss = criterion(logits, mapped)
            loss.backward()
            optimizer.step()
            running_loss += loss.item()
        print(f"Epoch {epoch}/{args.epochs} - Loss: {running_loss / max(len(loader), 1):.4f}")

    # Save PyTorch checkpoint
    pt_path = Path(args.out).with_suffix(".pt")
    torch.save(model.state_dict(), pt_path)
    print(f"Saved PyTorch weights: {pt_path}")

    # Export to LiteRT (.tflite) via ai-edge-torch
    model.eval().cpu()
    wrapped = nn.Sequential(model, nn.Softmax(dim=1))
    sample_input = (torch.randn(1, 3, 224, 224),)
    try:
        import ai_edge_torch
        edge_model = ai_edge_torch.convert(wrapped, sample_input)
        edge_model.export(args.out)
        print(f"Exported LiteRT model successfully: {args.out}")
    except ImportError:
        print("Package `ai-edge-torch` belum terpasang. Install dengan `pip install ai-edge-torch` untuk konversi .tflite.")


if __name__ == "__main__":
    main()
