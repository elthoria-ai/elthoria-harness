import SwiftUI
import PhotosUI

struct TacticalBattlemapCanvasView: View {
    let board: TacticalBoardModel?
    let darkTheme: Bool
    let statusNote: String?
    let onGenerateBoard: (String) -> Void
    let onMoveToken: (_ subjectId: String, _ x: Int, _ y: Int) -> Void
    let onToggleFog: () -> Void
    let onCalibrateBoard: () -> Void
    let onBoardPhotoSelected: (Data) -> Void
    let onDescribeActionToGm: (String) -> Void

    @State private var selectedBiome: String = "dungeon"
    @State private var scale: CGFloat = 1.0
    @State private var lastScale: CGFloat = 1.0
    @State private var pan: CGSize = CGSize(width: 20, height: 20)
    @State private var lastPan: CGSize = CGSize(width: 20, height: 20)
    @State private var selectedTokenId: String?
    @State private var selectedCell: (Int, Int)?
    @State private var showGridLines: Bool = true
    @State private var pickedPhotoItem: PhotosPickerItem?

    private let biomes = ["dungeon", "cave", "tavern", "wilderness", "ruins"]
    private let baseCellSize: CGFloat = 34
    private var accent: Color { VttColors.accent(dark: darkTheme) }

    private var selectedToken: TacticalTokenModel? {
        guard let id = selectedTokenId else { return nil }
        return board?.tokens.first { $0.id == id }
    }

    var body: some View {
        VStack(spacing: 8) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 6) {
                    Picker("Biome", selection: $selectedBiome) {
                        ForEach(biomes, id: \.self) { b in
                            Text(b.capitalized).tag(b)
                        }
                    }
                    .pickerStyle(.menu)

                    Button {
                        onGenerateBoard(selectedBiome)
                    } label: {
                        Label("Generate", systemImage: "sparkles")
                            .font(.caption.bold())
                    }
                    .buttonStyle(.borderedProminent)
                    .tint(accent)

                    if let b = board {
                        Button(b.fogOfWarEnabled ? "Fog On" : "Fog Off") { onToggleFog() }
                            .font(.caption)
                            .buttonStyle(.bordered)
                        Button("Grid") { showGridLines.toggle() }
                            .font(.caption)
                            .buttonStyle(.bordered)
                        Button("Recenter") {
                            scale = 1.0; lastScale = 1.0
                            pan = CGSize(width: 20, height: 20); lastPan = pan
                        }
                        .font(.caption)
                        .buttonStyle(.bordered)
                        Button(b.calibrated ? "Calibrated" : "Calibrate") { onCalibrateBoard() }
                            .font(.caption)
                            .buttonStyle(.bordered)
                        PhotosPicker(selection: $pickedPhotoItem, matching: .images) {
                            Label("Snap Board", systemImage: "camera.fill")
                                .font(.caption)
                        }
                        .buttonStyle(.bordered)
                        .onChange(of: pickedPhotoItem) { newItem in
                            guard let item = newItem else { return }
                            Task {
                                if let data = try? await item.loadTransferable(type: Data.self) {
                                    onBoardPhotoSelected(data)
                                }
                                pickedPhotoItem = nil
                            }
                        }
                    }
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

                if let b = board {
                    Canvas { ctx, size in
                        let cellPx = baseCellSize * scale
                        for y in 0..<b.height {
                            let rowStr = y < b.cells.count ? Array(b.cells[y]) : []
                            for x in 0..<b.width {
                                let left = pan.width + CGFloat(x) * cellPx
                                let top = pan.height + CGFloat(y) * cellPx
                                if left > size.width || top > size.height || left + cellPx < 0 || top + cellPx < 0 { continue }

                                let rect = CGRect(x: left, y: top, width: cellPx, height: cellPx)
                                let ch: Character = x < rowStr.count ? rowStr[x] : "."
                                ctx.fill(Path(rect), with: .color(cellColor(ch, biome: b.biome)))

                                if ch == "D" {
                                    ctx.fill(
                                        Path(CGRect(x: left + cellPx * 0.2, y: top + cellPx * 0.35, width: cellPx * 0.6, height: cellPx * 0.3)),
                                        with: .color(.orange)
                                    )
                                } else if ch == "L" || ch == "S" || ch == "T" {
                                    let dotCol: Color = ch == "L" ? .yellow : (ch == "S" ? .purple : VttColors.crimsonCombat)
                                    let r = cellPx * 0.18
                                    ctx.fill(
                                        Path(ellipseIn: CGRect(x: left + cellPx * 0.5 - r, y: top + cellPx * 0.5 - r, width: r * 2, height: r * 2)),
                                        with: .color(dotCol)
                                    )
                                }

                                if b.fogOfWarEnabled && !b.revealedCells.contains("\(x),\(y)") {
                                    ctx.fill(Path(rect), with: .color(Color(red: 0.03, green: 0.04, blue: 0.06).opacity(0.87)))
                                }

                                if showGridLines {
                                    ctx.stroke(Path(rect), with: .color(VttColors.gold.opacity(0.18)), lineWidth: 1)
                                }

                                if let sel = selectedCell, sel.0 == x && sel.1 == y {
                                    ctx.stroke(Path(rect.insetBy(dx: 1.5, dy: 1.5)), with: .color(VttColors.gold), lineWidth: 2.2)
                                }
                            }
                        }

                        // Pathfinder 5/10/5 movement ruler
                        if let tok = selectedToken, let sel = selectedCell, (tok.x != sel.0 || tok.y != sel.1) {
                            let p1 = CGPoint(x: pan.width + (CGFloat(tok.x) + 0.5) * cellPx, y: pan.height + (CGFloat(tok.y) + 0.5) * cellPx)
                            let p2 = CGPoint(x: pan.width + (CGFloat(sel.0) + 0.5) * cellPx, y: pan.height + (CGFloat(sel.1) + 0.5) * cellPx)
                            var line = Path()
                            line.move(to: p1)
                            line.addLine(to: p2)
                            let distFt = VttPlayParsers.distance5105Feet(x1: tok.x, y1: tok.y, x2: sel.0, y2: sel.1)
                            let col = distFt <= tok.speedFeet ? VttColors.gold : VttColors.crimsonCombat
                            ctx.stroke(line, with: .color(col), style: StrokeStyle(lineWidth: 3.5, dash: [10, 6]))
                        }

                        // Tokens
                        for tok in b.tokens {
                            if b.fogOfWarEnabled && tok.kind.uppercased() != "CHARACTER" && !b.revealedCells.contains("\(tok.x),\(tok.y)") {
                                continue
                            }
                            let cx = pan.width + (CGFloat(tok.x) + 0.5) * cellPx
                            let cy = pan.height + (CGFloat(tok.y) + 0.5) * cellPx
                            let r = cellPx * 0.38
                            let isSel = tok.id == selectedTokenId
                            let tokColor = tokenColor(tok)

                            if isSel {
                                let glow = r * 1.32
                                ctx.fill(
                                    Path(ellipseIn: CGRect(x: cx - glow, y: cy - glow, width: glow * 2, height: glow * 2)),
                                    with: .color(VttColors.gold.opacity(0.35))
                                )
                            }
                            let disk = Path(ellipseIn: CGRect(x: cx - r, y: cy - r, width: r * 2, height: r * 2))
                            ctx.fill(disk, with: .color(tokColor))
                            ctx.stroke(disk, with: .color(isSel ? VttColors.gold : .white.opacity(0.85)), lineWidth: isSel ? 3.0 : 1.5)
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
                                    handleTap(at: value.location, on: b)
                                } else {
                                    lastPan = pan
                                }
                            }
                    )
                    .simultaneousGesture(
                        MagnificationGesture()
                            .onChanged { factor in scale = min(3.0, max(0.45, lastScale * factor)) }
                            .onEnded { _ in lastScale = scale }
                    )

                    Text("\(b.name) · \(b.width)×\(b.height) · 5 ft/sq")
                        .font(.caption2.bold())
                        .foregroundStyle(VttColors.gold)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 4)
                        .background(VttColors.obsidianSurface.opacity(0.88), in: RoundedRectangle(cornerRadius: 7))
                        .overlay(RoundedRectangle(cornerRadius: 7).stroke(VttColors.gold.opacity(0.35), lineWidth: 1))
                        .padding(8)
                } else {
                    VStack(spacing: 10) {
                        Image(systemName: "square.grid.3x3.fill")
                            .font(.largeTitle)
                            .foregroundStyle(VttColors.gold)
                        Text("5-ft Tactical Battlemap")
                            .font(.headline)
                            .foregroundStyle(VttColors.gold)
                        Text("Generate a playable dungeon, cave, tavern, wilderness, or ruins map with Fog of War and Pathfinder 5/10/5 ft token movement.")
                            .font(.caption)
                            .foregroundStyle(.secondary)
                            .multilineTextAlignment(.center)
                        Button("Generate \(selectedBiome.capitalized) Map") { onGenerateBoard(selectedBiome) }
                            .buttonStyle(.borderedProminent)
                            .tint(VttColors.gold)
                    }
                    .padding(24)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                }
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity)

            if let b = board {
                HStack {
                    VStack(alignment: .leading, spacing: 2) {
                        Text(footerHeadline(for: b))
                            .font(.caption.bold())
                            .lineLimit(1)
                        Text("Tokens: " + b.tokens.map { "\($0.name) (\($0.x),\($0.y))" }.joined(separator: ", "))
                            .font(.system(size: 10, design: .monospaced))
                            .foregroundStyle(.secondary)
                            .lineLimit(1)
                    }
                    Spacer()
                    Button("Ask GM") {
                        let msg = selectedToken.map { tok in
                            "On battlemap '\(b.name)', \(tok.name) is at square (\(tok.x), \(tok.y)). What do I see around me?"
                        } ?? "Describe the current tactical situation on '\(b.name)'."
                        onDescribeActionToGm(msg)
                    }
                    .font(.caption2.bold())
                    .buttonStyle(.bordered)
                }
                .padding(.horizontal, 10)
                .padding(.vertical, 7)
                .background(VttColors.surface(dark: darkTheme), in: RoundedRectangle(cornerRadius: 10))
                .overlay(RoundedRectangle(cornerRadius: 10).stroke(accent.opacity(0.35), lineWidth: 1))
            }
        }
        .padding(.horizontal, 12)
        .padding(.vertical, 6)
    }

    private func handleTap(at pt: CGPoint, on b: TacticalBoardModel) {
        let cellPx = baseCellSize * scale
        let gx = Int(floor((pt.x - pan.width) / cellPx))
        let gy = Int(floor((pt.y - pan.height) / cellPx))
        guard gx >= 0 && gx < b.width && gy >= 0 && gy < b.height else { return }

        if let tok = b.tokens.first(where: { $0.x == gx && $0.y == gy }) {
            selectedTokenId = (selectedTokenId == tok.id) ? nil : tok.id
            selectedCell = (gx, gy)
        } else {
            selectedCell = (gx, gy)
            if let tok = selectedToken {
                let rowStr = gy < b.cells.count ? Array(b.cells[gy]) : []
                let ch: Character = gx < rowStr.count ? rowStr[gx] : "."
                if ch != "#" {
                    onMoveToken(tok.id, gx, gy)
                }
            }
        }
    }

    private func footerHeadline(for b: TacticalBoardModel) -> String {
        if let tok = selectedToken {
            if let sel = selectedCell, (sel.0 != tok.x || sel.1 != tok.y) {
                let dist = VttPlayParsers.distance5105Feet(x1: tok.x, y1: tok.y, x2: sel.0, y2: sel.1)
                return "\(tok.name) (\(tok.x),\(tok.y)) · Spd \(tok.speedFeet) ft · \(dist) ft"
            }
            return "\(tok.name) (\(tok.x),\(tok.y)) · Spd \(tok.speedFeet) ft"
        }
        if let sel = selectedCell {
            let room = b.rooms.first { sel.0 >= $0.x && sel.0 < $0.x + $0.width && sel.1 >= $0.y && sel.1 < $0.y + $0.height }
            return "Tile (\(sel.0),\(sel.1))" + (room.map { " · \($0.name)" } ?? "")
        }
        return "Tap a token, then tap any floor square to move (5/10/5 ft)"
    }

    private func tokenColor(_ tok: TacticalTokenModel) -> Color {
        switch tok.kind.uppercased() {
        case "CHARACTER", "PLAYER": return .blue
        case "MONSTER", "ENEMY": return VttColors.crimsonCombat
        case "NPC": return VttColors.emeraldHealthy
        default: return VttColors.gold
        }
    }

    private func cellColor(_ ch: Character, biome: String) -> Color {
        switch ch {
        case "#":
            if biome == "wilderness" { return Color(red: 0.12, green: 0.24, blue: 0.17) }
            if biome == "tavern" { return Color(red: 0.29, green: 0.20, blue: 0.14) }
            if biome == "cave" { return Color(red: 0.16, green: 0.14, blue: 0.13) }
            return Color(red: 0.12, green: 0.14, blue: 0.19)
        case "D": return Color(red: 0.63, green: 0.38, blue: 0.03)
        case "~": return Color(red: 0.11, green: 0.31, blue: 0.85)
        case "T": return Color(red: 0.50, green: 0.11, blue: 0.11)
        case "L": return Color(red: 0.52, green: 0.30, blue: 0.05)
        case "S": return Color(red: 0.30, green: 0.11, blue: 0.58)
        default:
            if biome == "wilderness" { return Color(red: 0.24, green: 0.36, blue: 0.23) }
            if biome == "tavern" { return Color(red: 0.42, green: 0.30, blue: 0.21) }
            if biome == "cave" { return Color(red: 0.27, green: 0.25, blue: 0.23) }
            return Color(red: 0.20, green: 0.23, blue: 0.29)
        }
    }
}
