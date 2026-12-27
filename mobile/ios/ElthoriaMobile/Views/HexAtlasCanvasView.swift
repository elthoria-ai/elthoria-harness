import SwiftUI

struct HexAtlasCanvasView: View {
    let hexMap: HexMapModel?
    let darkTheme: Bool
    let statusNote: String?
    let onGenerateWorld: () -> Void
    let onUpdateHex: (_ q: Int, _ r: Int, _ terrain: String?, _ explored: Bool?) -> Void
    let onOpenBattlemapForHex: (HexTileModel) -> Void
    let onAskGmAboutHex: (HexTileModel) -> Void
    let onAdvanceWeek: () -> Void
    let onOracleCheck: () -> Void

    @State private var scale: CGFloat = 1.0
    @State private var lastScale: CGFloat = 1.0
    @State private var pan: CGSize = CGSize(width: 28, height: 28)
    @State private var lastPan: CGSize = CGSize(width: 28, height: 28)
    @State private var selectedHexId: String?

    private let baseRadius: CGFloat = 24
    private let biomes = ["PLAINS", "FOREST", "HILLS", "MOUNTAIN", "SWAMP", "DESERT", "COAST", "OCEAN", "TUNDRA"]

    private var hexWidth: CGFloat { sqrt(3) * baseRadius }
    private var rowStep: CGFloat { 1.5 * baseRadius }
    private var accent: Color { VttColors.accent(dark: darkTheme) }

    private var selectedHex: HexTileModel? {
        guard let id = selectedHexId else { return nil }
        return hexMap?.tiles.first { $0.id == id }
    }

    var body: some View {
        VStack(spacing: 8) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    Button {
                        onGenerateWorld()
                    } label: {
                        Label(hexMap == nil ? "Generate World" : "New World", systemImage: "globe.americas.fill")
                            .font(.caption.bold())
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(accent)

                    Button("Recenter") {
                        scale = 1.0; lastScale = 1.0
                        pan = CGSize(width: 28, height: 28); lastPan = pan
                    }
                    .font(.caption)
                    .buttonStyle(.bordered)

                    Button("+1 Week") { onAdvanceWeek() }
                        .font(.caption)
                        .buttonStyle(.bordered)

                    Button("Fate Oracle") { onOracleCheck() }
                        .font(.caption)
                        .buttonStyle(.bordered)
                }
            }

            if let note = statusNote, !note.isEmpty {
                Text(note)
                    .font(.caption2)
                    .foregroundStyle(.secondary)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .lineLimit(2)
            }

            ZStack(alignment: .topLeading) {
                RoundedRectangle(cornerRadius: 12)
                    .fill(VttColors.obsidianMat)
                    .overlay(RoundedRectangle(cornerRadius: 12).stroke(accent.opacity(0.45), lineWidth: 1))

                if let map = hexMap, !map.tiles.isEmpty {
                    Canvas { ctx, size in
                        let rScaled = baseRadius * scale
                        for tile in map.tiles {
                            let cx = pan.width + (CGFloat(tile.q) * hexWidth + (tile.r % 2 != 0 ? hexWidth * 0.5 : 0) + hexWidth) * scale
                            let cy = pan.height + (CGFloat(tile.r) * rowStep + baseRadius * 1.4) * scale
                            if cx < -rScaled * 2 || cx > size.width + rScaled * 2 || cy < -rScaled * 2 || cy > size.height + rScaled * 2 {
                                continue
                            }
                            var path = Path()
                            for i in 0..<6 {
                                let angle = Double(60 * i - 30) * .pi / 180.0
                                let pt = CGPoint(x: cx + rScaled * CGFloat(cos(angle)), y: cy + rScaled * CGFloat(sin(angle)))
                                if i == 0 { path.move(to: pt) } else { path.addLine(to: pt) }
                            }
                            path.closeSubpath()

                            let baseCol = terrainColor(tile.terrain)
                            ctx.fill(path, with: .color(tile.explored ? baseCol : baseCol.opacity(0.55)))
                            let isSel = tile.id == selectedHexId
                            ctx.stroke(
                                path,
                                with: .color(isSel ? VttColors.gold : VttColors.gold.opacity(0.35)),
                                lineWidth: isSel ? 3.0 : 1.0
                            )

                            if let poi = tile.poiType, !poi.isEmpty {
                                let outer = max(4, rScaled * 0.34)
                                let inner = max(3, rScaled * 0.24)
                                ctx.fill(
                                    Path(ellipseIn: CGRect(x: cx - outer, y: cy - outer, width: outer * 2, height: outer * 2)),
                                    with: .color(VttColors.obsidianBg.opacity(0.85))
                                )
                                ctx.fill(
                                    Path(ellipseIn: CGRect(x: cx - inner, y: cy - inner, width: inner * 2, height: inner * 2)),
                                    with: .color(poiColor(poi))
                                )
                            }
                        }
                    }
                    .clipShape(RoundedRectangle(cornerRadius: 12))
                    .gesture(
                        DragGesture(minimumDistance: 0)
                            .onChanged { value in
                                if hypot(value.translation.width, value.translation.height) > 4 {
                                    pan = CGSize(
                                        width: lastPan.width + value.translation.width,
                                        height: lastPan.height + value.translation.height
                                    )
                                }
                            }
                            .onEnded { value in
                                if hypot(value.translation.width, value.translation.height) <= 6 {
                                    selectHex(at: value.location, in: map)
                                } else {
                                    lastPan = pan
                                }
                            }
                    )
                    .simultaneousGesture(
                        MagnificationGesture()
                            .onChanged { factor in
                                scale = min(3.0, max(0.45, lastScale * factor))
                            }
                            .onEnded { _ in
                                lastScale = scale
                            }
                    )

                    Text("\(map.title) · \(map.width)×\(map.height) (\(map.hexScaleMiles) mi/hex)")
                        .font(.caption2.bold())
                        .foregroundStyle(VttColors.gold)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(VttColors.obsidianSurface.opacity(0.88), in: RoundedRectangle(cornerRadius: 7))
                        .overlay(RoundedRectangle(cornerRadius: 7).stroke(VttColors.gold.opacity(0.35), lineWidth: 1))
                        .padding(8)
                } else {
                    VStack(spacing: 10) {
                        Image(systemName: "safari.fill")
                            .font(.largeTitle)
                            .foregroundStyle(VttColors.gold)
                        Text("Hex World Atlas")
                            .font(.headline)
                            .foregroundStyle(VttColors.gold)
                        Text("Generate a procedural Pathfinder 1e realm with biomes, settlements, factions, and dungeons.")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                            .multilineTextAlignment(.center)
                        Button("Generate World Atlas") { onGenerateWorld() }
                            .buttonStyle(.borderedProminent)
                            .tint(VttColors.gold)
                    }
                    .padding(24)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)

            if let hex = selectedHex {
                VStack(alignment: .leading, spacing: 6) {
                    HStack {
                        VStack(alignment: .leading, spacing: 2) {
                            Text(hex.name ?? "\(hex.terrain.capitalized) Hex")
                                .font(.subheadline.bold())
                                .foregroundStyle(accent)
                            Text("Hex (\(hex.q), \(hex.r)) · \(hex.terrain)\(hex.region.map { " · \($0)" } ?? "")")
                                .font(.system(size: 10, design: .monospaced))
                                .foregroundStyle(.secondary)
                        }
                        Spacer()
                        Text(hex.explored ? "EXPLORED" : "UNCHARTED")
                            .font(.system(size: 10, weight: .bold))
                            .foregroundStyle(hex.explored ? VttColors.emeraldHealthy : accent)
                    }
                    if let desc = hex.description {
                        Text(desc).font(.caption)
                    }
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 6) {
                            Button(hex.linkedBoardId != nil ? "Open Battlemap" : "Create Battlemap") {
                                onOpenBattlemapForHex(hex)
                            }
                            .font(.caption2.bold())
                            .buttonStyle(.borderedProminent)
                            .tint(accent)

                            Button("Explore in GM Chat") { onAskGmAboutHex(hex) }
                                .font(.caption2)
                                .buttonStyle(.bordered)

                            Button(hex.explored ? "Hide" : "Explore") {
                                onUpdateHex(hex.q, hex.r, nil, !hex.explored)
                            }
                            .font(.caption2)
                            .buttonStyle(.bordered)

                            Button("Biome ↻") {
                                let idx = biomes.firstIndex(of: hex.terrain) ?? 0
                                onUpdateHex(hex.q, hex.r, biomes[(idx + 1) % biomes.count], nil)
                            }
                            .font(.caption2)
                            .buttonStyle(.bordered)
                        }
                    }
                }
                .padding(10)
                .background(VttColors.surface(dark: darkTheme), in: RoundedRectangle(cornerRadius: 10))
                .overlay(RoundedRectangle(cornerRadius: 10).stroke(accent.opacity(0.45), lineWidth: 1))
            }
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 6)
    }

    private func selectHex(at point: CGPoint, in map: HexMapModel) {
        let wx = (point.x - pan.width) / scale
        let wy = (point.y - pan.height) / scale
        var best: HexTileModel?
        var bestDist = baseRadius * 1.15
        for tile in map.tiles {
            let cx = CGFloat(tile.q) * hexWidth + (tile.r % 2 != 0 ? hexWidth * 0.5 : 0) + hexWidth
            let cy = CGFloat(tile.r) * rowStep + baseRadius * 1.4
            let d = hypot(wx - cx, wy - cy)
            if d < bestDist {
                bestDist = d
                best = tile
            }
        }
        if let found = best { selectedHexId = found.id }
    }

    private func terrainColor(_ t: String) -> Color {
        switch t.uppercased() {
        case "OCEAN", "WATER": return Color(red: 0.11, green: 0.31, blue: 0.54)
        case "COAST": return Color(red: 0.18, green: 0.49, blue: 0.69)
        case "PLAINS", "GRASSLAND": return Color(red: 0.36, green: 0.54, blue: 0.28)
        case "FOREST", "WOODS": return Color(red: 0.18, green: 0.42, blue: 0.31)
        case "HILLS": return Color(red: 0.55, green: 0.48, blue: 0.29)
        case "MOUNTAIN", "MOUNTAINS": return Color(red: 0.42, green: 0.45, blue: 0.50)
        case "SWAMP", "MARSH": return Color(red: 0.25, green: 0.37, blue: 0.30)
        case "DESERT": return Color(red: 0.79, green: 0.65, blue: 0.42)
        case "TUNDRA", "SNOW": return Color(red: 0.61, green: 0.71, blue: 0.79)
        default: return Color(red: 0.30, green: 0.42, blue: 0.31)
        }
    }

    private func poiColor(_ poi: String) -> Color {
        switch poi.uppercased() {
        case "SETTLEMENT", "CITY", "TOWN": return .yellow
        case "DUNGEON": return VttColors.crimsonCombat
        case "RUINS": return .purple
        case "WATCHTOWER": return .cyan
        case "SHRINE": return VttColors.emeraldHealthy
        default: return VttColors.gold
        }
    }
}
