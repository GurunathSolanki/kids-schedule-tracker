#!/usr/bin/env python3
import os
import zlib
import struct

def make_png(width, height, color):
    r, g, b = color
    img_data = bytearray()
    for y in range(height):
        img_data.append(0) # filter type 0 (None)
        for x in range(width):
            img_data.append(r)
            img_data.append(g)
            img_data.append(b)
            
    compressed = zlib.compress(img_data)
    
    png = bytearray([137, 80, 78, 71, 13, 10, 26, 10])
    ihdr_data = struct.pack(">IIBBBBB", width, height, 8, 2, 0, 0, 0)
    png += struct.pack(">I", 13) + b"IHDR" + ihdr_data + struct.pack(">I", zlib.crc32(b"IHDR" + ihdr_data))
    png += struct.pack(">I", len(compressed)) + b"IDAT" + compressed + struct.pack(">I", zlib.crc32(b"IDAT" + compressed))
    png += struct.pack(">I", 0) + b"IEND" + struct.pack(">I", zlib.crc32(b"IEND"))
    
    return png

def main():
    # Mipmap densities & sizes
    densities = {
        "mipmap-mdpi": 48,
        "mipmap-hdpi": 72,
        "mipmap-xhdpi": 96,
        "mipmap-xxhdpi": 144,
        "mipmap-xxxhdpi": 192
    }
    
    res_dir = "app/src/main/res"
    cream_color = (251, 246, 239) # #FBF6EF
    
    for name, size in densities.items():
        dir_path = os.path.join(res_dir, name)
        os.makedirs(dir_path, exist_ok=True)
        
        # Write ic_launcher.png
        png_data = make_png(size, size, cream_color)
        
        for filename in ["ic_launcher.png", "ic_launcher_round.png"]:
            file_path = os.path.join(dir_path, filename)
            with open(file_path, "wb") as f:
                f.write(png_data)
            print(f"Generated {file_path} ({size}x{size})")

if __name__ == "__main__":
    main()
