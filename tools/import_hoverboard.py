"""Export the supplied free-format Blockbench model into textured entity quads.

Usage: python tools/import_hoverboard.py [path/to/hoverboard.bbmodel]
Only the Board group's presentation tilt is removed; part rotations and face UVs
are retained. The embedded PNG is extracted without modifying the artwork.
Zero-thickness panels retain both face UVs and require back-face culling at render
time so their coincident front/back quads do not cause depth flicker.
"""

import argparse
import base64
import json
import math
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "src/main/resources/assets/totallyspies"


def multiply(a, b):
    return [[sum(a[row][k] * b[k][column] for k in range(4)) for column in range(4)] for row in range(4)]


def identity():
    return [[float(row == column) for column in range(4)] for row in range(4)]


def translation(x, y, z):
    matrix = identity()
    matrix[0][3], matrix[1][3], matrix[2][3] = x, y, z
    return matrix


def rotation(origin, angles):
    x, y, z = map(math.radians, angles)
    cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    rx = [[1, 0, 0, 0], [0, cx, -sx, 0], [0, sx, cx, 0], [0, 0, 0, 1]]
    ry = [[cy, 0, sy, 0], [0, 1, 0, 0], [-sy, 0, cy, 0], [0, 0, 0, 1]]
    rz = [[cz, -sz, 0, 0], [sz, cz, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]
    return multiply(translation(*origin), multiply(rz, multiply(ry, multiply(rx, translation(*[-v for v in origin])))))


def transform(matrix, vertex):
    point = list(vertex) + [1]
    x, y, z = [sum(matrix[row][column] * point[column] for column in range(4)) for row in range(3)]
    # The source is a top-down XY board. Rotate it onto the XZ ground plane.
    return [-x / 12, 0.2 - z / 12, -(y - 10) / 12]


def export(source):
    model = json.loads(source.read_text(encoding="utf-8-sig"))
    texture = model["textures"][0]
    image = base64.b64decode(texture["source"].split(",", 1)[1], validate=True)
    if not image.startswith(b"\x89PNG\r\n\x1a\n"):
        raise ValueError("Expected an embedded PNG texture")
    width = texture.get("uv_width", model["resolution"]["width"])
    height = texture.get("uv_height", model["resolution"]["height"])
    elements = {element["uuid"]: element for element in model["elements"]}
    faces = []
    exported = set()

    def cube(element, parent):
        if element.get("export", True) is False or element.get("visibility", True) is False:
            return
        if element.get("type", "cube") != "cube":
            raise ValueError(f"Unsupported element: {element['name']}")
        matrix = multiply(parent, rotation(element.get("origin", [0, 0, 0]), element.get("rotation", [0, 0, 0])))
        x0, y0, z0 = element["from"]
        x1, y1, z1 = element["to"]
        corners = {
            "north": [(x1, y1, z0), (x1, y0, z0), (x0, y0, z0), (x0, y1, z0)],
            "south": [(x0, y1, z1), (x0, y0, z1), (x1, y0, z1), (x1, y1, z1)],
            "west": [(x0, y1, z0), (x0, y0, z0), (x0, y0, z1), (x0, y1, z1)],
            "east": [(x1, y1, z1), (x1, y0, z1), (x1, y0, z0), (x1, y1, z0)],
            "up": [(x0, y1, z0), (x0, y1, z1), (x1, y1, z1), (x1, y1, z0)],
            "down": [(x0, y0, z1), (x0, y0, z0), (x1, y0, z0), (x1, y0, z1)],
        }
        for direction, face in element["faces"].items():
            if face.get("texture") is None:
                continue
            vertices = [transform(matrix, corner) for corner in corners[direction]]
            a = [vertices[1][i] - vertices[0][i] for i in range(3)]
            b = [vertices[2][i] - vertices[0][i] for i in range(3)]
            normal = [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]
            length = math.sqrt(sum(value * value for value in normal))
            if length < 1e-10:
                continue
            normal = [value / length for value in normal]
            u0, v0, u1, v1 = face["uv"]
            uv = [(u0 / width, v0 / height), (u0 / width, v1 / height), (u1 / width, v1 / height), (u1 / width, v0 / height)]
            turns = (int(face.get("rotation", 0)) // 90) % 4
            uv = uv[turns:] + uv[:turns]
            faces.append({"vertices": [[round(value, 7) for value in vertex + list(tex)] for vertex, tex in zip(vertices, uv)],
                          "normal": [round(value, 7) for value in normal]})
        exported.add(element["uuid"])

    def walk(nodes, parent):
        for node in nodes:
            if isinstance(node, str):
                cube(elements[node], parent)
            elif node.get("export", True) and node.get("visibility", True):
                angles = [0, 0, 0] if node.get("name") == "Board" else node.get("rotation", [0, 0, 0])
                matrix = multiply(parent, rotation(node.get("origin", [0, 0, 0]), angles))
                walk(node.get("children", []), matrix)

    walk(model["outliner"], identity())
    if len(exported) != len(elements):
        raise ValueError(f"Exported {len(exported)} of {len(elements)} elements")
    target_model = ASSETS / "models/entity/hoverboard.json"
    target_texture = ASSETS / "textures/entity/hoverboard.png"
    target_model.parent.mkdir(parents=True, exist_ok=True)
    target_texture.parent.mkdir(parents=True, exist_ok=True)
    target_model.write_text(json.dumps({"source": source.name, "element_count": len(exported), "faces": faces}, separators=(",", ":")) + "\n")
    target_texture.write_bytes(image)
    points = [vertex for face in faces for vertex in face["vertices"]]
    print(f"Exported {len(exported)} cubes, {len(faces)} faces and the embedded {width}x{height} texture.")
    print("Bounds:", [[round(min(v[i] for v in points), 4), round(max(v[i] for v in points), 4)] for i in range(3)])


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", nargs="?", type=Path, default=ROOT / "art/hoverboard.bbmodel")
    export(parser.parse_args().source)
