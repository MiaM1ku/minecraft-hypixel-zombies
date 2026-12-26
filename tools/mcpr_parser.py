"""Fast streaming parser for Minecraft 1.8.x (protocol 47) ReplayMod .mcpr.zip files."""

from __future__ import annotations

import json
import struct
import zipfile
from typing import Any, BinaryIO, Dict, Iterator, List, Optional, Tuple


class Buffer:
    """Fast sequential binary reader over bytes/memoryview."""

    __slots__ = ("data", "pos", "length")

    def __init__(self, data: bytes | memoryview, pos: int = 0) -> None:
        self.data = data
        self.pos = pos
        self.length = len(data)

    def remaining(self) -> int:
        return self.length - self.pos

    def read_bytes(self, n: int) -> bytes:
        end = self.pos + n
        if end > self.length:
            raise EOFError(f"Need {n} bytes at {self.pos}/{self.length}")
        out = bytes(self.data[self.pos:end])
        self.pos = end
        return out

    def read_byte(self) -> int:
        val = self.data[self.pos]
        self.pos += 1
        return val - 256 if val >= 128 else val

    def read_ubyte(self) -> int:
        val = self.data[self.pos]
        self.pos += 1
        return val

    def read_bool(self) -> bool:
        val = self.data[self.pos]
        self.pos += 1
        return val != 0

    def read_short(self) -> int:
        val = struct.unpack_from(">h", self.data, self.pos)[0]
        self.pos += 2
        return val

    def read_ushort(self) -> int:
        val = struct.unpack_from(">H", self.data, self.pos)[0]
        self.pos += 2
        return val

    def read_int(self) -> int:
        val = struct.unpack_from(">i", self.data, self.pos)[0]
        self.pos += 4
        return val

    def read_long(self) -> int:
        val = struct.unpack_from(">q", self.data, self.pos)[0]
        self.pos += 8
        return val

    def read_float(self) -> float:
        val = struct.unpack_from(">f", self.data, self.pos)[0]
        self.pos += 4
        return val

    def read_double(self) -> float:
        val = struct.unpack_from(">d", self.data, self.pos)[0]
        self.pos += 8
        return val

    def read_varint(self) -> int:
        num_read = 0
        result = 0
        data = self.data
        pos = self.pos
        while True:
            read = data[pos]
            pos += 1
            result |= (read & 0x7F) << (7 * num_read)
            num_read += 1
            if num_read > 5:
                raise ValueError("VarInt is too big")
            if (read & 0x80) == 0:
                break
        self.pos = pos
        if result & (1 << 31):
            result -= 1 << 32
        return result

    def read_string(self) -> str:
        length = self.read_varint()
        if length < 0:
            raise ValueError(f"Negative string length: {length}")
        raw = self.read_bytes(length)
        return raw.decode("utf-8", errors="replace")

    def read_uuid(self) -> str:
        hi, lo = struct.unpack_from(">QQ", self.data, self.pos)
        self.pos += 16
        h = f"{hi:016x}{lo:016x}"
        return f"{h[0:8]}-{h[8:12]}-{h[12:16]}-{h[16:20]}-{h[20:32]}"

    def read_position(self) -> Tuple[int, int, int]:
        """Minecraft 1.8 packed block position (26-bit X, 12-bit Y, 26-bit Z)."""
        val = struct.unpack_from(">Q", self.data, self.pos)[0]
        self.pos += 8
        x = val >> 38
        y = (val >> 26) & 0xFFF
        z = val & 0x3FFFFFF
        if x >= 1 << 25:
            x -= 1 << 26
        if y >= 1 << 11:
            y -= 1 << 12
        if z >= 1 << 25:
            z -= 1 << 26
        return (x, y, z)

    def read_nbt(self) -> Optional[Any]:
        """Read a single unnamed/named root NBT compound (or TAG_End = None)."""
        tag_type = self.read_ubyte()
        if tag_type == 0:
            return None
        name_len = self.read_ushort()
        _name = self.read_bytes(name_len).decode("utf-8", errors="replace")
        return self._read_nbt_payload(tag_type)

    def _read_nbt_payload(self, tag_type: int) -> Any:
        if tag_type == 1:  # Byte
            return self.read_byte()
        elif tag_type == 2:  # Short
            return self.read_short()
        elif tag_type == 3:  # Int
            return self.read_int()
        elif tag_type == 4:  # Long
            return self.read_long()
        elif tag_type == 5:  # Float
            return self.read_float()
        elif tag_type == 6:  # Double
            return self.read_double()
        elif tag_type == 7:  # Byte Array
            length = self.read_int()
            return self.read_bytes(length)
        elif tag_type == 8:  # String
            length = self.read_ushort()
            return self.read_bytes(length).decode("utf-8", errors="replace")
        elif tag_type == 9:  # List
            elem_type = self.read_ubyte()
            length = self.read_int()
            if length <= 0:
                return []
            return [self._read_nbt_payload(elem_type) for _ in range(length)]
        elif tag_type == 10:  # Compound
            out: Dict[str, Any] = {}
            while True:
                t = self.read_ubyte()
                if t == 0:
                    break
                nlen = self.read_ushort()
                k = self.read_bytes(nlen).decode("utf-8", errors="replace")
                out[k] = self._read_nbt_payload(t)
            return out
        elif tag_type == 11:  # Int Array
            length = self.read_int()
            vals = struct.unpack_from(f">{length}i", self.data, self.pos)
            self.pos += 4 * length
            return list(vals)
        else:
            raise ValueError(f"Unknown NBT tag type: {tag_type}")

    def read_slot(self) -> Optional[Dict[str, Any]]:
        """Minecraft 1.8 Slot structure."""
        item_id = self.read_short()
        if item_id == -1:
            return None
        count = self.read_byte()
        damage = self.read_short()
        nbt = self.read_nbt()
        return {"id": item_id, "count": count, "damage": damage, "nbt": nbt}

    def read_entity_metadata(self) -> Dict[int, Tuple[int, Any]]:
        """Minecraft 1.8 Entity Metadata dictionary: index -> (type_id, value)."""
        meta: Dict[int, Tuple[int, Any]] = {}
        while True:
            item = self.read_ubyte()
            if item == 0x7F:
                break
            index = item & 0x1F
            vtype = item >> 5
            if vtype == 0:
                val = self.read_byte()
            elif vtype == 1:
                val = self.read_short()
            elif vtype == 2:
                val = self.read_int()
            elif vtype == 3:
                val = self.read_float()
            elif vtype == 4:
                val = self.read_string()
            elif vtype == 5:
                val = self.read_slot()
            elif vtype == 6:
                val = (self.read_int(), self.read_int(), self.read_int())
            elif vtype == 7:
                val = (self.read_float(), self.read_float(), self.read_float())
            else:
                raise ValueError(f"Unknown metadata type {vtype} at index {index}")
            meta[index] = (vtype, val)
        return meta


def chat_json_to_legacy(raw: str) -> str:
    """Convert Minecraft 1.8 JSON chat component into legacy §-formatted text."""
    try:
        obj = json.loads(raw)
    except Exception:
        return raw

    color_map = {
        "black": "§0",
        "dark_blue": "§1",
        "dark_green": "§2",
        "dark_aqua": "§3",
        "dark_red": "§4",
        "dark_purple": "§5",
        "gold": "§6",
        "gray": "§7",
        "dark_gray": "§8",
        "blue": "§9",
        "green": "§a",
        "aqua": "§b",
        "red": "§c",
        "light_purple": "§d",
        "yellow": "§e",
        "white": "§f",
    }

    def render(node: Any) -> str:
        if isinstance(node, str):
            return node
        if isinstance(node, list):
            return "".join(render(x) for x in node)
        if not isinstance(node, dict):
            return str(node)
        prefix = ""
        color = node.get("color")
        if color in color_map:
            prefix += color_map[color]
        if node.get("bold"):
            prefix += "§l"
        if node.get("italic"):
            prefix += "§o"
        if node.get("underlined"):
            prefix += "§n"
        if node.get("strikethrough"):
            prefix += "§m"
        if node.get("obfuscated"):
            prefix += "§k"
        text = node.get("text", "")
        if "translate" in node and not text:
            text = f"[{node['translate']}]"
            if "with" in node:
                text += "(" + ", ".join(render(w) for w in node["with"]) + ")"
        extra = "".join(render(e) for e in node.get("extra", []))
        return prefix + text + extra

    return render(obj)


def strip_color(text: str) -> str:
    """Remove §x formatting codes."""
    out = []
    i = 0
    n = len(text)
    while i < n:
        if text[i] == "§" and i + 1 < n:
            i += 2
        else:
            out.append(text[i])
            i += 1
    return "".join(out)


def read_varint_from_bytes(buf: bytes) -> Tuple[int, int]:
    """Return (packet_id, offset_after_varint) from packet bytes."""
    b0 = buf[0]
    if b0 < 0x80:
        return b0, 1
    num_read = 0
    result = 0
    pos = 0
    while True:
        read = buf[pos]
        pos += 1
        result |= (read & 0x7F) << (7 * num_read)
        num_read += 1
        if (read & 0x80) == 0:
            break
    return result, pos


def iter_mcpr_packets(
    mcpr_path: str,
    wanted_play_ids: Optional[set[int]] = None,
    max_packets: Optional[int] = None,
) -> Iterator[Tuple[int, int, bytes, int]]:
    """
    Stream Play-state clientbound packets from an .mcpr.zip file.

    Yields (timestamp_ms, packet_id, raw_packet_bytes, payload_offset).
    Skips Login state automatically (first packet is Login Success 0x02).
    """
    unpack_hdr = struct.Struct(">ii").unpack
    with zipfile.ZipFile(mcpr_path, "r") as zf:
        with zf.open("recording.tmcpr", "r") as f:
            read = f.read
            in_login = True
            count = 0
            while True:
                hdr = read(8)
                if len(hdr) < 8:
                    break
                ts, length = unpack_hdr(hdr)
                if length <= 0:
                    continue
                data = read(length)
                if len(data) < length:
                    break
                pid, offset = read_varint_from_bytes(data)
                if in_login:
                    # MCPR starts with Login Success (0x02) -> immediately transitions to Play state.
                    if pid == 0x02:
                        in_login = False
                        continue
                    # Some recordings might already start with Play Join Game (0x01)
                    if pid == 0x01:
                        in_login = False
                    else:
                        continue
                if wanted_play_ids is None or pid in wanted_play_ids:
                    yield ts, pid, data, offset
                count += 1
                if max_packets is not None and count >= max_packets:
                    break
