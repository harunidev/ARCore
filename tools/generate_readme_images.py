from pathlib import Path
from typing import Callable, Tuple

from PIL import Image, ImageDraw, ImageFont

CANVAS = (1600, 900)
BG_COLOR = (10, 12, 20)
GRID_COLOR = (34, 38, 60)
TEXT_COLOR = (240, 240, 240)


def draw_grid(draw: ImageDraw.ImageDraw, spacing: int = 80) -> None:
    """Arka plana hafif bir grid ekler."""
    for x in range(0, CANVAS[0], spacing):
        draw.line([(x, 0), (x, CANVAS[1])], fill=GRID_COLOR, width=1)
    for y in range(0, CANVAS[1], spacing):
        draw.line([(0, y), (CANVAS[0], y)], fill=GRID_COLOR, width=1)


def furniture_scene(draw: ImageDraw.ImageDraw) -> None:
    draw.rectangle([(150, 500), (1450, 780)], fill=(35, 40, 55))
    draw.rectangle([(350, 540), (800, 760)], fill=(219, 130, 109))
    draw.rectangle([(900, 560), (1320, 620)], fill=(120, 135, 205))
    draw.rectangle([(910, 620), (950, 760)], fill=(50, 60, 90))
    draw.ellipse([(250, 430), (370, 550)], fill=(255, 222, 89))
    draw.line([(350, 520), (350, 780)], fill=(255, 255, 255), width=3)
    draw.line([(350, 520), (800, 520)], fill=(255, 255, 255), width=3)
    draw.text((360, 500), "Koltuk", fill=TEXT_COLOR)
    draw.text((920, 530), "Yemek Masası", fill=TEXT_COLOR)


def measurement_scene(draw: ImageDraw.ImageDraw, font: ImageFont.ImageFont) -> None:
    draw.rectangle([(200, 300), (1400, 700)], outline=(80, 120, 80), width=4)
    for x in range(220, 1400, 120):
        draw.line([(x, 300), (x, 700)], fill=(60, 90, 60))
    for y in range(320, 700, 120):
        draw.line([(200, y), (1400, y)], fill=(60, 90, 60))
    p1, p2 = (420, 520), (1240, 420)
    draw.ellipse([(p1[0] - 15, p1[1] - 15), (p1[0] + 15, p1[1] + 15)], fill=(255, 90, 90))
    draw.ellipse([(p2[0] - 15, p2[1] - 15), (p2[0] + 15, p2[1] + 15)], fill=(255, 90, 90))
    draw.line([p1, p2], fill=(255, 190, 90), width=6)
    draw.polygon(
        [(420, 450), (1240, 350), (1240, 370), (440, 470)],
        fill=None,
        outline=(180, 220, 255),
    )
    draw.text((760, 460), "4.32 m", font=font, fill=TEXT_COLOR)


def navigation_scene(draw: ImageDraw.ImageDraw, font: ImageFont.ImageFont) -> None:
    rooms = [
        (250, 250, 600, 500),
        (650, 250, 980, 500),
        (1030, 250, 1350, 500),
        (250, 530, 650, 750),
        (700, 530, 1350, 820),
    ]
    for box in rooms:
        draw.rectangle(box, outline=(90, 120, 160), width=4)
    path = [(280, 650), (500, 650), (500, 400), (820, 400), (820, 720), (1200, 720)]
    draw.line(path, fill=(255, 140, 0), width=10, joint="curve")
    for node in path:
        draw.ellipse(
            [(node[0] - 15, node[1] - 15), (node[0] + 15, node[1] + 15)],
            fill=(0, 200, 180),
        )
    draw.text((300, 620), "Başlangıç", font=font, fill=TEXT_COLOR)
    draw.text((1180, 690), "Varış", font=font, fill=TEXT_COLOR)


def cloud_scene(draw: ImageDraw.ImageDraw, font: ImageFont.ImageFont) -> None:
    draw.ellipse([(600, 180), (1000, 360)], fill=(145, 110, 200))
    centers = [(900, 520), (500, 540), (1150, 620)]
    for idx, center in enumerate(centers, start=1):
        x, y = center
        draw.rectangle([(x - 90, y - 60), (x + 90, y + 60)], fill=(25, 30, 45))
        draw.rectangle([(x - 80, y - 50), (x + 80, y + 30)], fill=(210, 210, 210))
        draw.line([(x, y + 30), (x, y + 90)], fill=(180, 180, 180), width=8)
        draw.rectangle([(x - 20, y + 90), (x + 20, y + 120)], fill=(25, 30, 45))
        draw.text((x - 40, y - 45), f"Cihaz {idx}", font=font, fill=TEXT_COLOR)
        draw.line([(800, 360), (x, y - 60)], fill=(200, 170, 255), width=4)
    draw.text((730, 220), "Cloud Anchor", font=font, fill=TEXT_COLOR)


def create_feature_cards(output_dir: Path) -> None:
    font_title = ImageFont.load_default()
    font_body = ImageFont.load_default()

    scenes: Tuple[Tuple[str, str, Callable[[ImageDraw.ImageDraw], None]], ...] = (
        ("furniture.png", "Mobilya Yerleşimi", lambda d: furniture_scene(d)),
        ("measurement.png", "AR Ölçüm", lambda d: measurement_scene(d, font_body)),
        ("navigation.png", "İç Mekân Navigasyonu", lambda d: navigation_scene(d, font_body)),
        ("cloud_anchors.png", "Bulut Çapaları", lambda d: cloud_scene(d, font_body)),
    )

    for filename, title, painter in scenes:
        img = Image.new("RGB", CANVAS, color=BG_COLOR)
        draw = ImageDraw.Draw(img)
        draw_grid(draw)
        draw.rectangle([(0, 0), (CANVAS[0], 160)], fill=(20, 24, 40))
        draw.text((60, 70), title, font=font_title, fill=TEXT_COLOR)
        painter(draw)
        img.save(output_dir / filename, format="PNG")


def main() -> None:
    output_dir = Path("docs/images")
    output_dir.mkdir(parents=True, exist_ok=True)
    create_feature_cards(output_dir)


if __name__ == "__main__":
    main()

