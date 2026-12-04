"""Regenerates every model, metadata file and texture: python tools/generate_assets.py"""
import os
import sys

sys.path.insert(0, os.path.dirname(__file__))
import gen_models
import gen_textures

OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "loyaldestroyer")

if __name__ == "__main__":
    gen_models.generate(OUT)
    gen_textures.generate(OUT)
    print("assets generated")
