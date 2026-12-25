#pragma once
#include <cstdint>
#include <cstring>
#include <span>
#include <vector>

namespace pkmnstadium {
// Yay0 decompression (the format inside Stadium's PERS-SZP assets).
inline std::vector<uint8_t> yay0(std::span<const uint8_t> y) {
    auto be32 = [](auto bytes, size_t i) {
        return (uint32_t(bytes[i]) << 24) | (uint32_t(bytes[i+1]) << 16) |
               (uint32_t(bytes[i+2]) << 8) | bytes[i+3];
    };
    if (y.size() < 16 || std::memcmp(y.data(), "Yay0", 4) != 0) return {};
    const uint32_t size = be32(y, 4);
    if (size > 0x800000) return {};
    size_t links = be32(y, 8), chunks = be32(y, 12), masks = 16;
    std::vector<uint8_t> d;
    d.reserve(size);
    uint32_t mask = 0;
    int bits = 0;
    while (d.size() < size) {
        if (bits == 0) {
            if (masks + 4 > y.size()) return {};
            mask = be32(y, masks);
            masks += 4;
            bits = 32;
        }
        if (mask & 0x80000000u) {
            if (chunks >= y.size()) return {};
            d.push_back(uint8_t(y[chunks++]));
        } else {
            if (links + 2 > y.size()) return {};
            const uint32_t link = (uint32_t(uint8_t(y[links])) << 8) | uint8_t(y[links + 1]);
            links += 2;
            const uint32_t dist = (link & 0xFFF) + 1;
            uint32_t count = link >> 12;
            if (count == 0) {
                if (chunks >= y.size()) return {};
                count = uint8_t(y[chunks++]) + 18;
            } else {
                count += 2;
            }
            if (dist > d.size() || count > size - d.size()) return {};
            for (uint32_t i = 0; i < count; ++i) d.push_back(d[d.size() - dist]);
        }
        mask <<= 1;
        --bits;
    }
    return d;
}

} // namespace pkmnstadium
