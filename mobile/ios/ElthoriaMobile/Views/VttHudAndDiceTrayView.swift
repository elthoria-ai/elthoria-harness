import SwiftUI

struct VttHudRibbonView: View {
    let dashboard: VttDashboardModel
    let darkTheme: Bool
    let onAdjustHeroHp: (Int) -> Void
    let onOpenHeroEditor: () -> Void
    let onToggleCombat: () -> Void
    let onNextTurn: () -> Void

    private var accent: Color { VttColors.accent(dark: darkTheme) }

    var body: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                // Campaign & Pathfinder 1e Crest
                hudPill(border: accent.opacity(0.4)) {
                    Image(systemName: "shield.fill")
                        .foregroundStyle(accent)
                        .font(.caption)
                    VStack(alignment: .leading, spacing: 1) {
                        Text(dashboard.systemName.uppercased())
                            .font(.system(size: 9, weight: .bold))
                            .foregroundStyle(accent)
                        Text(dashboard.campaignName)
                            .font(.caption.weight(.semibold))
                            .lineLimit(1)
                    }
                }

                // Hero Vitality Card
                hudPill(border: accent.opacity(0.4)) {
                    Image(systemName: "heart.fill")
                        .foregroundStyle(dashboard.heroActive ? VttColors.emeraldHealthy : .secondary)
                        .font(.caption)
                    if dashboard.heroActive {
                        let frac = dashboard.heroMaxHp > 0
                            ? min(1.0, max(0.0, Double(dashboard.heroCurrentHp) / Double(dashboard.heroMaxHp)))
                            : 0.0
                        let barColor: Color = frac <= 0.25 ? VttColors.crimsonCombat
                            : (frac <= 0.50 ? VttColors.amberBloodied : VttColors.emeraldHealthy)
                        VStack(alignment: .leading, spacing: 2) {
                            Button("\(dashboard.heroName) · \(dashboard.heroSubtitle)") {
                                onOpenHeroEditor()
                            }
                            .buttonStyle(.plain)
                            .font(.system(size: 10, weight: .semibold))
                            .lineLimit(1)
                            HStack(spacing: 5) {
                                ZStack(alignment: .leading) {
                                    RoundedRectangle(cornerRadius: 3)
                                        .fill(Color.primary.opacity(0.14))
                                        .frame(width: 44, height: 5)
                                    RoundedRectangle(cornerRadius: 3)
                                        .fill(barColor)
                                        .frame(width: 44 * frac, height: 5)
                                }
                                Text("\(dashboard.heroCurrentHp)/\(dashboard.heroMaxHp) HP · AC \(dashboard.heroAc)")
                                    .font(.system(size: 10, weight: .bold, design: .monospaced))
                                Button("−") { onAdjustHeroHp(-1) }
                                    .font(.caption.bold())
                                    .foregroundStyle(VttColors.crimsonCombat)
                                Button("+") { onAdjustHeroHp(1) }
                                    .font(.caption.bold())
                                    .foregroundStyle(VttColors.emeraldHealthy)
                            }
                        }
                    } else {
                        Button {
                            onOpenHeroEditor()
                        } label: {
                            VStack(alignment: .leading, spacing: 1) {
                                Text("PARTY HERO")
                                    .font(.system(size: 9, weight: .bold))
                                    .foregroundStyle(accent)
                                Text("Tap to bind hero")
                                    .font(.caption2)
                                    .foregroundStyle(.secondary)
                            }
                        }
                        .buttonStyle(.plain)
                    }
                }

                // World & Scene Beacon
                hudPill(border: accent.opacity(0.4)) {
                    Image(systemName: "safari.fill")
                        .foregroundStyle(accent)
                        .font(.caption)
                    VStack(alignment: .leading, spacing: 1) {
                        Text(dashboard.worldActive ? "WK \(dashboard.worldWeek) · \(dashboard.worldSeason.uppercased())" : "WORLD & SCENE")
                            .font(.system(size: 9, weight: .bold))
                            .foregroundStyle(accent)
                        Text(dashboard.mapHex.isEmpty ? dashboard.sceneTitle : "\(dashboard.sceneTitle) [Hex \(dashboard.mapHex)]")
                            .font(.caption.weight(.semibold))
                            .lineLimit(1)
                    }
                }

                // Combat / Initiative Tracker
                hudPill(
                    border: dashboard.combatActive ? VttColors.crimsonCombat : accent.opacity(0.4),
                    fill: dashboard.combatActive ? VttColors.crimsonCombat.opacity(0.16) : VttColors.surface(dark: darkTheme)
                ) {
                    Image(systemName: dashboard.combatActive ? "flame.fill" : "moon.stars.fill")
                        .foregroundStyle(dashboard.combatActive ? VttColors.crimsonCombat : VttColors.emeraldHealthy)
                        .font(.caption)
                    Button {
                        onToggleCombat()
                    } label: {
                        VStack(alignment: .leading, spacing: 1) {
                            Text(dashboard.combatActive ? "INITIATIVE ACTIVE" : "TABLE PACE")
                                .font(.system(size: 9, weight: .bold))
                                .foregroundStyle(dashboard.combatActive ? VttColors.crimsonCombat : accent)
                            Text(dashboard.combatActive
                                 ? "Rd \(dashboard.combatRound) · T\(dashboard.combatTurn) \(dashboard.currentActor)"
                                 : "Exploration (tap to fight)")
                                .font(.caption.weight(.semibold))
                                .lineLimit(1)
                        }
                    }
                    .buttonStyle(.plain)

                    if dashboard.combatActive {
                        Button("Next") { onNextTurn() }
                            .font(.caption2.bold())
                            .padding(.horizontal, 7)
                            .padding(.vertical, 3)
                            .background(VttColors.crimsonCombat.opacity(0.22), in: Capsule())
                            .foregroundStyle(VttColors.crimsonCombat)
                    }
                }
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 6)
        }
        .background(VttColors.background(dark: darkTheme))
    }

    @ViewBuilder
    private func hudPill<Content: View>(
        border: Color,
        fill: Color? = nil,
        @ViewBuilder content: () -> Content
    ) -> some View {
        HStack(spacing: 6) {
            content()
        }
        .padding(.horizontal, 9)
        .padding(.vertical, 5)
        .background(fill ?? VttColors.surface(dark: darkTheme), in: RoundedRectangle(cornerRadius: 9))
        .overlay(RoundedRectangle(cornerRadius: 9).stroke(border, lineWidth: 1))
    }
}

struct PolyhedralDiceTrayView: View {
    let darkTheme: Bool
    let onSendRollToGm: (String) -> Void

    private let diceSides = [4, 6, 8, 10, 12, 20, 100]
    @State private var modifier: Int = 0
    @State private var lastRoll: MobileDiceRoll?

    private var accent: Color { VttColors.accent(dark: darkTheme) }

    var body: some View {
        VStack(spacing: 5) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 5) {
                    Image(systemName: "die.face.5.fill")
                        .foregroundStyle(accent)
                        .font(.caption)

                    ForEach(diceSides, id: \.self) { sides in
                        let isD20 = sides == 20
                        Button("d\(sides)") {
                            lastRoll = VttPlayParsers.rollDie(sides: sides, modifier: modifier)
                        }
                        .font(.system(size: 11, weight: .bold, design: .monospaced))
                        .padding(.horizontal, 8)
                        .padding(.vertical, 5)
                        .background(isD20 ? accent.opacity(0.20) : Color.primary.opacity(0.06), in: RoundedRectangle(cornerRadius: 6))
                        .overlay(RoundedRectangle(cornerRadius: 6).stroke(isD20 ? accent : Color.secondary.opacity(0.35), lineWidth: 1))
                        .foregroundStyle(isD20 ? accent : .primary)
                    }

                    HStack(spacing: 4) {
                        Button("−") { modifier = max(-20, modifier - 1) }
                            .font(.caption.bold())
                            .padding(.horizontal, 5)
                        Text(modifier >= 0 ? "+\(modifier)" : "\(modifier)")
                            .font(.system(size: 11, weight: .bold, design: .monospaced))
                        Button("+") { modifier = min(30, modifier + 1) }
                            .font(.caption.bold())
                            .padding(.horizontal, 5)
                    }
                    .padding(.vertical, 3)
                    .background(VttColors.surface(dark: darkTheme), in: RoundedRectangle(cornerRadius: 6))
                    .overlay(RoundedRectangle(cornerRadius: 6).stroke(Color.secondary.opacity(0.35), lineWidth: 1))
                }
            }

            if let roll = lastRoll {
                HStack {
                    Text(roll.expression)
                        .font(.system(size: 11, design: .monospaced))
                        .foregroundStyle(.secondary)
                    Text("= \(roll.total)")
                        .font(.system(size: 14, weight: .heavy, design: .monospaced))
                        .foregroundStyle(roll.isCritSuccess ? .yellow : (roll.isCritFail ? VttColors.crimsonCombat : accent))
                    if roll.isCritSuccess {
                        Text("NAT 20")
                            .font(.system(size: 9, weight: .black))
                            .padding(.horizontal, 5)
                            .padding(.vertical, 2)
                            .background(.yellow, in: RoundedRectangle(cornerRadius: 4))
                            .foregroundStyle(.black)
                    } else if roll.isCritFail {
                        Text("NAT 1")
                            .font(.system(size: 9, weight: .black))
                            .padding(.horizontal, 5)
                            .padding(.vertical, 2)
                            .background(VttColors.crimsonCombat, in: RoundedRectangle(cornerRadius: 4))
                            .foregroundStyle(.white)
                    }
                    Spacer()
                    Button {
                        onSendRollToGm(roll.chatMessage)
                    } label: {
                        Label("Send to GM", systemImage: "paperplane.fill")
                            .font(.caption2.bold())
                    }
                    .buttonStyle(.bordered)
                    .controlSize(.mini)
                }
            }
        }
        .padding(.horizontal, 10)
        .padding(.vertical, 6)
        .background(VttColors.surface(dark: darkTheme), in: RoundedRectangle(cornerRadius: 10))
        .overlay(RoundedRectangle(cornerRadius: 10).stroke(accent.opacity(0.35), lineWidth: 1))
    }
}

struct HeroSheetModalView: View {
    let dashboard: VttDashboardModel
    let onSave: (_ name: String, _ ancestry: String, _ className: String, _ level: Int, _ maxHp: Int, _ currentHp: Int, _ ac: Int) -> Void
    @Environment(\.dismiss) private var dismiss

    @State private var name: String = ""
    @State private var ancestry: String = "Human"
    @State private var className: String = "Fighter"
    @State private var level: Int = 3
    @State private var maxHp: Int = 28
    @State private var currentHp: Int = 28
    @State private var ac: Int = 17

    var body: some View {
        NavigationStack {
            Form {
                Section("Identity (Pathfinder 1e)") {
                    TextField("Hero Name", text: $name)
                    TextField("Ancestry", text: $ancestry)
                    TextField("Class", text: $className)
                    Stepper("Level: \(level)", value: $level, in: 1...20)
                }
                Section("Vitality & Defense") {
                    Stepper("Max HP: \(maxHp)", value: $maxHp, in: 1...500)
                    Stepper("Current HP: \(currentHp)", value: $currentHp, in: 0...max(1, maxHp))
                    Stepper("Armor Class: \(ac)", value: $ac, in: 1...60)
                }
            }
            .navigationTitle("Hero Sheet")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        let cleanName = name.trimmingCharacters(in: .whitespacesAndNewlines)
                        onSave(
                            cleanName.isEmpty ? "Aric Vance" : cleanName,
                            ancestry.isEmpty ? "Human" : ancestry,
                            className.isEmpty ? "Fighter" : className,
                            level, maxHp, min(currentHp, maxHp), ac
                        )
                        dismiss()
                    }
                }
            }
            .onAppear {
                name = dashboard.heroName.isEmpty ? "Aric Vance" : dashboard.heroName
                if dashboard.heroMaxHp > 0 {
                    maxHp = dashboard.heroMaxHp
                    currentHp = dashboard.heroCurrentHp
                }
                if dashboard.heroAc > 0 {
                    ac = dashboard.heroAc
                }
            }
        }
    }
}
