// language.cpp - see language.h.
//
// Stadium keeps all its text in one archive, "textdata" (pret's name; US ROM
// 0x783760). Layout: 8 zero bytes, u32 total size, u32 section count, then one
// 16-byte entry per section (u32 offset from the archive start, u32 size, two
// words the game uses at run time). The game loads the header once
// (2E110.c func_8002D510) and each section on demand from archive + offset.
//
// The European versions are different builds of the code, but their textdata
// has the same layout and the same sections in the same order, plus one
// European-only section at the end that the US code never asks for. So we
// leave the US code alone and:
//   - put the other language's whole archive in the runtime's ROM extension
//     (served to PI reads at ROM offset 0x02000000 and up), and
//   - rewrite the US header in place so each of the 46 US sections points
//     there (offset = 0x02000000 - 0x783760 + its offset in that archive).
// Nothing from any ROM is stored in this project; it's read at start-up.

#include "language.h"

#include <algorithm>
#include <array>
#include <atomic>
#include <cctype>
#include <cstdio>
#include <filesystem>
#include <fstream>
#include <mutex>
#ifdef __ANDROID__
#include <miniz.h>
#include "yay0.h"
#endif

#include "app_paths.h"
#include "librecomp/game.hpp"

namespace pkmnstadium::language {
namespace {

constexpr uint32_t kUsTextdata = 0x783760;
constexpr uint32_t kUsSections = 46;
constexpr uint32_t kHeaderSize = 0x10 + kUsSections * 0x10;

std::mutex g_mutex;
std::vector<uint8_t> g_archive; // the archive the game reads (empty = US, from the ROM)

uint32_t be32(const uint8_t* p) {
    return (uint32_t(p[0]) << 24) | (uint32_t(p[1]) << 16) | (uint32_t(p[2]) << 8) | uint32_t(p[3]);
}

void put_be32(uint8_t* p, uint32_t v) {
    p[0] = uint8_t(v >> 24); p[1] = uint8_t(v >> 16); p[2] = uint8_t(v >> 8); p[3] = uint8_t(v);
}

std::string cfg_value(const std::string& key) {
    std::ifstream cfg(exe_dir() / "launcher.cfg");
    std::string line;
    while (std::getline(cfg, line)) {
        if (line.rfind(key + "=", 0) == 0) {
            std::string v = line.substr(key.size() + 1);
            while (!v.empty() && std::isspace(static_cast<unsigned char>(v.back()))) v.pop_back();
            return v;
        }
    }
    return "";
}

// Reads an N64 ROM in any of the three byte orders and returns it big-endian (.z64).
std::vector<uint8_t> read_z64(const std::filesystem::path& path) {
    std::ifstream f(path, std::ios::binary);
    std::vector<uint8_t> rom((std::istreambuf_iterator<char>(f)), std::istreambuf_iterator<char>());
    if (rom.size() < 0x1000) return {};
    if (rom[0] == 0x37 && rom[1] == 0x80) { // .v64: 16-bit swapped
        for (size_t i = 0; i + 1 < rom.size(); i += 2) std::swap(rom[i], rom[i + 1]);
    } else if (rom[0] == 0x40 && rom[1] == 0x12) { // .n64: 32-bit little-endian
        for (size_t i = 0; i + 3 < rom.size(); i += 4) {
            std::swap(rom[i], rom[i + 3]);
            std::swap(rom[i + 1], rom[i + 2]);
        }
    }
    if (rom[0] != 0x80 || rom[1] != 0x37) return {};
    return rom;
}

// Checks a textdata archive at `at`: sane header, every section inside it.
bool valid_archive(const std::vector<uint8_t>& rom, size_t at, uint32_t min_sections) {
    if (at + 0x10 > rom.size()) return false;
    const uint8_t* p = rom.data() + at;
    if (be32(p) != 0 || be32(p + 4) != 0) return false;
    const uint32_t size = be32(p + 8), count = be32(p + 12);
    if (count < min_sections || count > 64 || size < 0x10 + count * 0x10 || size > 0x40000) return false;
    if (at + size > rom.size()) return false;
    for (uint32_t k = 0; k < count; ++k) {
        const uint32_t off = be32(p + 0x10 + k * 0x10), sz = be32(p + 0x14 + k * 0x10);
        if (off < 0x10 + count * 0x10 || off > size || sz > size - off) return false;
    }
    return true;
}

// Finds the text archive in another version of Stadium: a valid archive with
// 46-47 sections whose section 37 is the move-name table (165 strings, the
// first starting right after the table), as in the US one.
size_t find_archive(const std::vector<uint8_t>& rom) {
    constexpr uint32_t kMoveSection = 37, kMoves = 165;
    for (size_t at = 0x100000; at + 0x400 < rom.size(); at += 0x10) {
        if (rom[at + 8] != 0 || rom[at + 12] != 0 || rom[at + 13] != 0 || rom[at + 14] != 0) continue;
        const uint32_t count = rom[at + 15];
        if (count != kUsSections && count != kUsSections + 1) continue;
        if (!valid_archive(rom, at, kUsSections)) continue;
        if (be32(rom.data() + at + 0x14 + kMoveSection * 0x10) < 4 + kMoves * 4) continue;
        const uint8_t* moves = rom.data() + at + be32(rom.data() + at + 0x10 + kMoveSection * 0x10);
        if (be32(moves) != kMoves || be32(moves + 4) != 4 + kMoves * 4) continue;
        return at;
    }
    return 0;
}

#ifdef __ANDROID__
// Layouts of the four supported European dumps, in artwork column order.
enum Region { Germany, France, Spain, Italy };
struct Layout {
    Region region;
    const char* name;
    uint32_t rom_crc, team_crc, audio_crc, audio_size, jpeg;
};
constexpr Layout layouts[] = {
    {Germany, "German",  0x9F22A945, 0x5A23896D, 0x47685BE6, 0xA37C00, 0x3D6130},
    {France,  "French",  0x5DD92D4C, 0x59F87A44, 0xAAC2CA0C, 0xA39790, 0x3D62D0},
    {Spain,   "Spanish", 0xF02CD5EB, 0xEB3A59CB, 0x99588B6E, 0xA695C0, 0x3D6340},
    {Italy,   "Italian", 0xF155C465, 0x5A5ACB55, 0x884CB7C3, 0xA68AA0, 0x3D62A0},
};

// func_8002BFC4 (2C1C0.c) loads built-in teams from this archive.
// Only change nickname bytes in the runtime cartridge, before the game
// copies a team. Never substitute by nickname in a player's party.
bool install_trainer_names(uint8_t* rdram, std::span<const uint8_t> us,
                           std::span<const uint8_t> local, const Layout& layout) {
    constexpr size_t base = 0x898000, european = 0x876000, size = 0x31EB0;
    if (us.size() < base + size || local.size() < european + size) return false;
    const auto src = local.subspan(european, size);
    const auto dst = us.subspan(base, size);
    if (mz_crc32(0, dst.data(), size) != 0x393084A6u ||
        mz_crc32(0, src.data(), size) != layout.team_crc) return false;

    std::vector<uint8_t> teams(dst.begin(), dst.end());
    for (size_t i = 0; i < 62; ++i) {
        // Two rounds of 31 entries. 0..22 are trainer groups, 29 is
        // the built-in quick battle pair. All others are rental pools.
        if (i % 31 > 22 && i % 31 != 29) continue;
        const size_t group = be32(src.data() + 16 * (i + 1));
        if (group > size - 4) return false;
        const size_t count = be32(src.data() + group);
        if (count > (size - group - 4) / 0x230) return false;
        for (size_t j = 0; j < count; ++j) {
            const size_t team = group + 4 + j * 0x230;
            const size_t slots = src[team + 0x37];
            if (slots > 6 || slots != dst[team + 0x37]) return false;
            for (size_t k = 0; k < slots; ++k) {
                const size_t mon = team + 0x38 + k * 0x54;
                const size_t name = mon + 0x30;
                if (src[mon] != dst[mon] || src[name + 10] != 0) return false;
                std::copy_n(src.data() + name, 11, teams.data() + name);
            }
        }
    }
    if (!recomp::patch_rom(base, teams.data(), size)) return false;
    for (size_t i = 0; i < size; ++i)
        rdram[(0x30000000u + base + i) ^ 3] = teams[i];
    return true;
}

// 373A0.c reads six bank offsets relative to the US archive base.
bool install_audio(uint8_t* rdram, std::span<const uint8_t> us, std::span<const uint8_t> local,
                   const Layout& layout, std::vector<uint8_t>& extension) {
    constexpr size_t base = 0x15C0000, source = 0x1596000, us_size = 0xA2C050;
    if (us.size() < recomp::rom_extension_base || local.size() < source + layout.audio_size) return false;
    const auto audio = local.subspan(source, layout.audio_size);
    if (mz_crc32(0, us.data() + base, us_size) != 0x826B6BBBu ||
        mz_crc32(0, audio.data(), audio.size()) != layout.audio_crc ||
        be32(audio.data()) != audio.size()) return false;

    // The Spanish and Italian archives extend past 32 MiB. Keep all announcer streams
    // together in bank 4. Move banks 5 and 6 together so their difference
    // still gives the correct DMA length. Leave text and artwork intact.
    const bool split = base + audio.size() > recomp::rom_extension_base;
    const size_t resident = split ? be32(audio.data() + 20) : audio.size();
    if (resident < us_size || resident > audio.size() || base + resident > recomp::rom_extension_base ||
        !std::all_of(us.begin() + base + us_size, us.begin() + base + resident,
                     [](uint8_t b) { return b == 0xFF; })) return false;

    uint8_t header[28];
    if (split) {
        const size_t offset = (extension.size() + 15) & ~size_t(15);
        const uint32_t target = recomp::rom_extension_base + offset;
        const uint32_t delta = target - base - resident;
        std::copy_n(audio.data(), sizeof header, header);
        for (size_t field : {0, 20, 24}) put_be32(header + field, be32(header + field) + delta);
        extension.resize(offset);
        extension.insert(extension.end(), audio.begin() + resident, audio.end());
        for (size_t i = resident; i < audio.size(); ++i)
            rdram[(0x30000000u + target + i - resident) ^ 3] = audio[i];
    }
    if (!recomp::patch_rom(base, audio.data(), resident)) return false;
    if (split && !recomp::patch_rom(base, header, sizeof header)) return false;
    for (size_t i = 0; i < resident; ++i)
        rdram[(0x30000000u + base + i) ^ 3] = split && i < sizeof header ? header[i] : audio[i];
    return true;
}
#endif

// US v1.0, pret 29BA0.h: a 0x54-byte party record starts with the
// 1-based Pokédex number. The nickname at +0x30 is ten bytes plus NUL.
struct SpeciesName {
    std::string original;
    uint32_t localized = 0;
};
std::array<SpeciesName, 151> species;
std::atomic<bool> names_ready{false};

void prepare_names(uint8_t* rdram, std::span<const uint8_t> us, std::span<const uint8_t> archive) {
    // Section 36 has the same Pokédex order in all versions. Do this before
    // redirecting the US archive header. The renderer needs a guest pointer,
    // so mirror this section at the extension's KSEG1 cart address, just as
    // librecomp mirrors the original 32 MiB cart. No party/save bytes change.
    constexpr size_t entry = 0x10 + 36 * 0x10;
    constexpr uint32_t cart = 0xB0000000u + recomp::rom_extension_base;
    const auto table = [](std::span<const uint8_t> data) -> std::span<const uint8_t> {
        const uint32_t off = be32(data.data() + entry);
        const uint32_t size = be32(data.data() + entry + 4);
        if (off > data.size() || size > data.size() - off || size < 4 + 151 * 4 ||
            be32(data.data() + off) != 151) return {};
        return data.subspan(off, size);
    };
    const auto original = table(us.subspan(kUsTextdata));
    const auto local = table(archive);
    if (original.empty() || local.empty()) return;
    const uint32_t section = cart + be32(archive.data() + entry);
    const auto name = [](std::span<const uint8_t> data, uint32_t off) -> std::string {
        if (off < 4 + 151 * 4 || off >= data.size()) return {};
        size_t n = 0;
        while (n <= 10 && off + n < data.size() && data[off + n]) {
            // The game also passes names as printf format strings.
            if (data[off + n] < 0x20 || data[off + n] == '%') return {};
            ++n;
        }
        if (n > 10 || off + n == data.size()) return {};
        return std::string(reinterpret_cast<const char*>(data.data() + off), n);
    };
    for (size_t i = 0; i < species.size(); ++i) {
        const auto src = name(original, be32(original.data() + 4 + 4 * i));
        const uint32_t off = be32(local.data() + 4 + 4 * i);
        const auto dst = name(local, off);
        if (src.empty() || dst.empty() || src == dst) continue;
        species[i] = {src, section + off};
    }
    for (size_t i = 0; i < local.size(); ++i)
        rdram[((section - 0x80000000u) + i) ^ 3] = local[i];
}

} // namespace

// Called only for display. A nickname matching another species stays intact.
extern "C" uint32_t stadium_display_name(const uint8_t* rdram, uint32_t addr) {
    if (!names_ready.load() || addr < 0x80000030u || addr > 0x80800000u - 11 || (addr & 3)) return addr;
    const auto byte = [rdram](uint32_t a) { return rdram[(a - 0x80000000u) ^ 3]; };
    const uint8_t dex = byte(addr - 0x30);
    if (!dex || dex > species.size()) return addr;
    const auto& item = species[dex - 1];
    if (!item.localized) return addr;
    for (size_t i = 0; i <= item.original.size(); ++i)
        if (byte(addr + i) != uint8_t(item.original.c_str()[i])) return addr;
    return item.localized;
}

#ifdef __ANDROID__
namespace {
// The US loader allocates by decompressed size. European compressed sizes differ,
// so never write a European stream into a US-sized compressed allocation.
// Identify each original by size AND CRC of its word-swapped RDRAM image.
enum class ArtRole { Image, CommonMenu, MainMenu, StadiumMenu, StadiumModel, Model123, Model167, Model168 };
struct Artwork {
    uint32_t offsets[4]; // Germany, France, Spain, Italy. Zero keeps the US data.
    uint32_t size;
    uint32_t us_crc;
    ArtRole role = ArtRole::Image;
    uint32_t local_size = size;
};

constexpr Artwork artwork[] = {
    {{0,         0x05ECA20, 0x05F0440, 0x05EDDA0}, 0x0F900, 0xA853E5ACu}, // order_select_ui
    {{0x04971D0, 0x0493C60, 0x04973E0, 0x0493C90}, 0x4ADD0, 0x54F4E1E5u}, // common_menu0_ui
    {{0x04B5500, 0x04B2230, 0x04B62E0, 0x04B2320}, 0x03F20, 0x5CFF10CFu}, // common_menu1_ui
    {{0x04B6660, 0x04B3390, 0x04B7440, 0x04B3480}, 0x2E480, 0x921F311Au, ArtRole::CommonMenu}, // common_menu2_ui
    {{0x04C9CA0, 0x04C5E60, 0x04C9350, 0x04C5EF0}, 0x49760, 0xCB4B8CE1u}, // area_select_ui
    {{0x04E36F0, 0x04DFEB0, 0x04E3A80, 0x04E10A0}, 0x305C0, 0x14FCBE46u, ArtRole::MainMenu}, // menu_select_ui
    {{0x04FBB10, 0x04F7DB0, 0x04FB780, 0x04F9200}, 0x2EE60, 0x7FCCE32Bu, ArtRole::StadiumMenu}, // stadium_select_ui
    {{0x0521FA0, 0x051E2A0, 0x0521C70, 0x051F6E0}, 0x0EAA0, 0xB6D24300u}, // title_ui
    {{0x05F7060, 0x05F3C60, 0x05F6A90, 0x05F4AE0}, 0x25560, 0xAA358658u}, // cup_ball_select_ui
    {{0x060A8F0, 0x0607600, 0x060B4E0, 0x06090B0}, 0x41210, 0xB082B7CFu}, // trade_select_ui
    {{0x061B280, 0x0617E20, 0x061B1F0, 0x0619240}, 0xCD590, 0xAA3E8BF1u}, // kids_club_select_ui
    {{0x0665C00, 0x0663190, 0x0666FF0, 0x0664A80}, 0x03400, 0x4F3F332Bu}, // gym_leader_castle_clear_gfx
    {{0x066D830, 0x066B090, 0x066EC50, 0x066C660}, 0x548A0, 0xCF12D78Bu}, // kids_club_game_ui
    {{0x068FFC0, 0x068BE50, 0x0690AA0, 0x068CC90}, 0x0CB50, 0x8D765EF5u}, // cup_clear_ui
    {{0x06A1120, 0x069D0F0, 0x06A1FA0, 0x069E180}, 0x08400, 0xD991DBFEu}, // victory_palace_plate_text
    {{0x06C2730, 0x06BE600, 0x06C34B0, 0x06BF690}, 0x0B8A0, 0x42C7CDA3u}, // battle_ui
    {{0x06CC6D0, 0x06C8360, 0x06CD360, 0x06C93A0}, 0x23260, 0xFA26D0F3u}, // badge_ui
    {{0x06E1DF0, 0x06DCCB0, 0x06E1740, 0x06DD9C0}, 0x1A660, 0xF4FEF337u}, // gym_leader_castle_ui
    {{0x057C1E0, 0x0578540, 0x057BF10, 0x05798B0}, 0x0A750, 0x6696AC29u, ArtRole::StadiumModel}, // Stadium model 6
    {{0x121F4F0, 0x121F500, 0x121F500, 0x121F500}, 0x32640, 0xFE3F6FB1u, ArtRole::Model123}, // Pokemon model 123
    {{0x14D1BA0, 0x14D1BB0, 0x14D1BB0, 0x0000000}, 0x0B310, 0xC93658E1u, ArtRole::Model167, 0x0C690}, // model 167
    {{0x14D6BD0, 0x14D6BE0, 0x0000000, 0x0000000}, 0x0A840, 0x33E98672u, ArtRole::Model168, 0x0A380}, // model 168
};

using Images = std::array<std::vector<uint8_t>, std::size(artwork)>;
Images images;
std::atomic<bool> art_ready{false};

// Convert regional packing to the segment offsets used by the US display lists.
void arrange_art(Region region, ArtRole role, std::vector<uint8_t>& data) {
    auto begin = data.begin();
    switch (role) {
    case ArtRole::CommonMenu: // common menu: the 36x36 button precedes the controller icons
        if (region == Spain) break;
        std::rotate(begin + 0x6C00, begin + 0x7620, begin + 0x14F00);
        break;
    case ArtRole::MainMenu: { // main menu: warning, round badge and panel moved to front
        if (region == France) {
            std::rotate(begin + 0xF240, begin + 0x15E40, begin + 0x1E9A0);
            break;
        }
        if (region == Spain) {
            std::rotate(begin, begin + 0xA20, begin + 0xF240);
            break;
        }
        auto de = data;
        auto move = [&](size_t src, size_t end, size_t dst) {
            std::copy(de.begin() + src, de.begin() + end, begin + dst);
        };
        move(0x7C40, 0x16460, 0);
        move(0, 0xA20, 0xE820);
        move(0x16460, 0x1EFC0, 0xF240);
        move(0x1040, 0x7C40, 0x17DA0);
        move(0x1EFC0, 0x230C0, 0x1E9A0);
        move(0xA20, 0x1040, 0x22AA0);
        break;
    }
    case ArtRole::StadiumMenu: // Stadium selection: round badge
        if (region != Germany && region != Italy) break;
        std::rotate(begin + 0x28EC0, begin + 0x294E0, begin + 0x2EE60);
        break;
    default: break;
    }
}

bool install_art(uint8_t* rdram, std::span<const uint8_t> us,
                 std::span<const uint8_t> local, const Layout& layout, std::vector<uint8_t>& extension) {
    constexpr size_t bg = 0x3CB130, entry = bg + 0x40; // backgrounds[3]
    const size_t jpeg = layout.jpeg, jpeg_size = 0x9940;
    if (us.size() != 0x2000000 || local.size() != 0x2000000 ||
        mz_crc32(0, local.data(), local.size()) != layout.rom_crc ||
        be32(us.data() + entry) != 0x184C0 || be32(us.data() + entry + 4) != 0x7470 ||
        mz_crc32(0, us.data() + 0x3E35F0, 0x7470) != 0x3F27FF05u ||
        mz_crc32(0, us.data() + 0x880B10, 3200) != 0x476DCA19u)
        return false;

    Images prepared;
    for (size_t i = 0; i < prepared.size(); ++i) {
        const auto& spec = artwork[i];
        const auto address = spec.offsets[layout.region];
        if (!address) continue;
        const auto bytes = local.subspan(address);
        if (std::memcmp(bytes.data(), "PERS-SZP", 8) || be32(bytes.data() + 8) != 24 ||
            be32(bytes.data() + 12) != spec.local_size) return false;
        auto& data = prepared[i];
        data = yay0(bytes.subspan(24));
        if (data.size() != spec.local_size) return false;
        arrange_art(layout.region, spec.role, data);
        for (size_t j = 0; j < data.size(); j += 4)
            std::reverse(data.begin() + j, data.begin() + j + 4);
    }

    // The European JPEG is larger. Append it after textdata; PI reads the
    // relocated entry through the same ROM extension as the language text.
    const auto offset = (extension.size() + 15) & ~size_t(15);
    extension.resize(offset);
    extension.insert(extension.end(), local.begin() + jpeg, local.begin() + jpeg + jpeg_size);
    uint8_t header[8];
    put_be32(header, uint32_t(recomp::rom_extension_base + offset - bg));
    put_be32(header + 4, jpeg_size);
    auto patch = [rdram](uint32_t at, const uint8_t* data, size_t size) {
        if (!recomp::patch_rom(at, data, size)) return false;
        for (size_t i = 0; i < size; ++i) rdram[(0x30000000u + at + i) ^ 3] = data[i];
        return true;
    };
    // Only the Jynx icon differs in the 152-entry raw RGBA16 archive.
    if (!patch(entry, header, sizeof header) ||
        !patch(0x880B10, local.data() + 0x85EB10, 40 * 40 * 2)) return false;
    images = std::move(prepared);
    art_ready.store(true);
    return true;
}

} // namespace

extern "C" void stadium_localize_art(uint8_t* rdram, uint32_t dst, uint32_t size) {
    if (!art_ready.load() || dst < 0x80000000u || dst >= 0x80800000u ||
        (dst & 3) || size > 0x80800000u - dst) return;
    auto* out = rdram + (dst - 0x80000000u);
    for (size_t i = 0; i < images.size(); ++i) {
        const auto& spec = artwork[i];
        if (images[i].empty() || spec.size != size || mz_crc32(0, out, size) != spec.us_crc) continue;
        // The model fragments also contain code, geometry and relocations.
        // Only copy their verified texels, never an entire European fragment.
        const auto* src = images[i].data();
        switch (spec.role) {
        case ArtRole::StadiumModel: std::memcpy(out + 0x5180, src + 0x5180, 0x800); break;
        case ArtRole::Model123: std::memcpy(out + 0x1040, src + 0x1040, 0x400); break;
        case ArtRole::Model167:
        case ArtRole::Model168:
            // Gold and silver 32x32 RGBA16 maps. The localized model changes
            // both the order of the texture descriptors and the fragment size.
            std::memcpy(out + (spec.role == ArtRole::Model167 ? 0x2140 : 0x1D78), src + 0x840, 0x800);
            std::memcpy(out + (spec.role == ArtRole::Model167 ? 0x3940 : 0x2D78), src + 0x1840, 0x800);
            break;
        default: std::memcpy(out, src, size); break;
        }
        return;
    }
}
#endif

void apply(uint8_t* rdram) {
#ifdef __ANDROID__
    art_ready.store(false);
#endif
    const std::string lang = cfg_value("language");
    if (lang.empty() || lang == "en") return;
    const char region = lang == "es" ? 'S' : lang == "fr" ? 'F' : lang == "de" ? 'D' : lang == "it" ? 'I' : 0;
    if (region == 0) {
        std::fprintf(stderr, "[language] unknown language '%s'; keeping English\n", lang.c_str());
        return;
    }
    std::filesystem::path path = cfg_value("language_rom");
    if (!path.empty() && path.is_relative()) path = exe_dir() / path;
    if (path.empty() || !std::filesystem::exists(path)) {
        std::fprintf(stderr, "[language] %s chosen but its Stadium ROM isn't set or is missing; keeping English\n", lang.c_str());
        return;
    }
    const std::vector<uint8_t> other = read_z64(path);
    // Game code at 0x3B: "NPO" + region (E = US, S = Spain, F = France, D = Germany, I = Italy).
    if (other.size() < 0x40 || other[0x3B] != 'N' || other[0x3C] != 'P' || other[0x3D] != 'O' || other[0x3E] != uint8_t(region)) {
        std::fprintf(stderr, "[language] %s isn't the %s version of Pokemon Stadium; keeping English\n",
                     path.filename().string().c_str(), lang == "es" ? "Spanish" : lang == "de" ? "German" : lang == "it" ? "Italian" : "French");
        return;
    }
    const size_t at = find_archive(other);
    const std::span<const uint8_t> us = recomp::get_rom();
    if (at == 0 || us.size() < kUsTextdata + kHeaderSize || be32(us.data() + kUsTextdata + 12) != kUsSections) {
        std::fprintf(stderr, "[language] text not found (other ROM at 0x%zX); keeping English\n", at);
        return;
    }
    std::vector<uint8_t> archive(other.begin() + at, other.begin() + at + be32(other.data() + at + 8));

    prepare_names(rdram, us, archive);

    // The US header, with every section pointing into the other archive.
    std::vector<uint8_t> header(us.begin() + kUsTextdata, us.begin() + kUsTextdata + kHeaderSize);
    put_be32(header.data() + 8, uint32_t(archive.size()));
    for (uint32_t k = 0; k < kUsSections; ++k) {
        uint8_t* e = header.data() + 0x10 + k * 0x10;
        put_be32(e, recomp::rom_extension_base - kUsTextdata + be32(archive.data() + 0x10 + k * 0x10));
        put_be32(e + 4, be32(archive.data() + 0x14 + k * 0x10));
        put_be32(e + 8, 0);
        put_be32(e + 12, 0);
    }
    if (!recomp::patch_rom(kUsTextdata, header.data(), header.size())) {
        std::fprintf(stderr, "[language] couldn't patch the text header; keeping English\n");
        return;
    }
    {
        std::lock_guard lock(g_mutex);
        g_archive = archive;
    }
#ifdef __ANDROID__
    const auto& layout = layouts[region == 'D' ? Germany : region == 'F' ? France : region == 'I' ? Italy : Spain];
    const bool art = install_art(rdram, us, other, layout, archive);
    const bool teams = install_trainer_names(rdram, us, other, layout);
    const bool audio = install_audio(rdram, us, other, layout, archive);
    std::fprintf(stderr, "[language] %s ROM: artwork=%s, trainer nicknames=%s, audio=%s\n",
                 layout.name, art ? "ready" : "US fallback", teams ? "ready" : "US fallback",
                 audio ? (region == 'I' ? "6 banks, 658 announcer clips" : "6 banks, 657 announcer clips") : "US fallback");
#endif
    recomp::set_rom_extension(std::move(archive));
    names_ready.store(true);
    std::fprintf(stderr, "[language] %s text from %s (archive at 0x%zX, %u sections)\n",
                 lang.c_str(), path.filename().string().c_str(), at, be32(other.data() + at + 12));
}

std::vector<std::string> text_section(int section) {
    std::vector<uint8_t> archive;
    {
        std::lock_guard lock(g_mutex);
        archive = g_archive;
    }
    if (archive.empty()) {
        const std::span<const uint8_t> rom = recomp::get_rom();
        if (rom.size() < kUsTextdata + 0x10) return {};
        const uint32_t size = be32(rom.data() + kUsTextdata + 8);
        if (rom.size() < kUsTextdata + size) return {};
        archive.assign(rom.begin() + kUsTextdata, rom.begin() + kUsTextdata + size);
    }
    if (section < 0 || uint32_t(section) >= be32(archive.data() + 12)) return {};
    const uint32_t off = be32(archive.data() + 0x10 + section * 0x10);
    const uint32_t size = be32(archive.data() + 0x14 + section * 0x10);
    if (off + size > archive.size() || size < 4) return {};
    const uint8_t* d = archive.data() + off;
    // A string table: u32 count, then u32 offsets from the section start.
    const uint32_t count = be32(d);
    if (count == 0 || 4 + count * 4 > size) return {};
    std::vector<std::string> out;
    for (uint32_t i = 0; i < count; ++i) {
        const uint32_t s = be32(d + 4 + i * 4);
        if (s >= size) break;
        const uint8_t* end = std::find(d + s, d + size, uint8_t(0));
        out.emplace_back(reinterpret_cast<const char*>(d + s), reinterpret_cast<const char*>(end));
    }
    return out;
}

} // namespace pkmnstadium::language
