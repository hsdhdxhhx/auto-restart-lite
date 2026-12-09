import math
from pathlib import Path
from PIL import Image, ImageDraw


def main() -> None:
    scale = 4
    size = 512 * scale
    img = Image.new("RGBA", (size, size), (15, 20, 30, 255))
    draw = ImageDraw.Draw(img)

    # Outer rounded frame
    margin = 28 * scale
    frame_box = [margin, margin, size - margin, size - margin]
    draw.rounded_rectangle(
        frame_box,
        radius=88 * scale,
        fill=(22, 30, 46, 255),
        outline=(56, 189, 248, 255),
        width=14 * scale,
    )

    cx = size / 2
    cy = size / 2

    # Subtle inner clock ring
    inner_r = 152 * scale
    draw.ellipse(
        [cx - inner_r, cy - inner_r, cx + inner_r, cy + inner_r],
        outline=(45, 62, 89, 255),
        width=8 * scale,
    )

    # Main circular restart arc (clockwise from -40 deg to 230 deg)
    arc_r = 128 * scale
    arc_width = 28 * scale
    arc_box = [cx - arc_r, cy - arc_r, cx + arc_r, cy + arc_r]
    draw.arc(arc_box, start=-40, end=230, fill=(56, 189, 248, 255), width=arc_width)

    # Clockwise arrowhead at the 230 deg end
    mid_r = arc_r - arc_width / 2
    tip_angle = math.radians(260)
    base_angle = math.radians(226)
    tip_pt = (cx + mid_r * math.cos(tip_angle), cy + mid_r * math.sin(tip_angle))
    outer_pt = (
        cx + (mid_r + 32 * scale) * math.cos(base_angle),
        cy + (mid_r + 32 * scale) * math.sin(base_angle),
    )
    inner_pt = (
        cx + (mid_r - 32 * scale) * math.cos(base_angle),
        cy + (mid_r - 32 * scale) * math.sin(base_angle),
    )
    draw.polygon([tip_pt, outer_pt, inner_pt], fill=(56, 189, 248, 255))

    # Minimalist clock hands in amber/gold
    hand_color = (245, 158, 11, 255)
    hand_width = 16 * scale
    draw.line([(cx, cy), (cx, cy - 66 * scale)], fill=hand_color, width=hand_width)
    draw.line(
        [(cx, cy), (cx + 46 * scale, cy + 28 * scale)],
        fill=hand_color,
        width=hand_width,
    )
    dot_r = 14 * scale
    draw.ellipse(
        [cx - dot_r, cy - dot_r, cx + dot_r, cy + dot_r],
        fill=hand_color,
    )

    output_img = img.resize((512, 512), Image.Resampling.LANCZOS)
    output_path = Path(__file__).resolve().parent / "icon.png"
    output_img.save(output_path, format="PNG")
    print(f"Generated {output_path}")


if __name__ == "__main__":
    main()
