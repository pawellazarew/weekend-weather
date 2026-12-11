import SwiftUI

struct WeatherHero: View {
    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @ScaledMetric(relativeTo: .largeTitle) private var temperatureSize = 62.0
    let city: String
    let forecast: Forecast
    let day: WeatherDay

    var body: some View {
        let weather = day.midday(calendar: forecast.calendar)
        let values = day.hours.compactMap(\.temperature)
        let blue = Color(hex: colorScheme == .dark ? 0x203D5B : 0xD4E8FA)
        let pale = Color(hex: colorScheme == .dark ? 0x172C41 : 0xF5FAFF)

        VStack(alignment: .leading, spacing: 10) {
            Label(city, systemImage: "location.fill")
                .font(.headline)
            Text(forecast.formatted(day.date, "d MMMM"))
                .font(.subheadline.weight(.medium))
            Text(temperatureLabel(weather?.temperature))
                .font(.system(size: temperatureSize, weight: .semibold, design: .rounded))
                .minimumScaleFactor(0.65)
                .lineLimit(1)
            Text(weather?.condition ?? "Погода неизвестна")
                .font(.subheadline.weight(.semibold))
            Text("От \(temperatureLabel(values.min())) до \(temperatureLabel(values.max()))")
                .font(.subheadline)
        }
        .frame(maxWidth: .infinity, minHeight: 220, alignment: .leading)
        .padding(.horizontal, 22)
        .padding(.vertical, 10)
        .background {
            ZStack(alignment: .trailing) {
                LinearGradient(colors: [blue, pale], startPoint: .topTrailing, endPoint: .bottomLeading)
                if !dynamicTypeSize.isAccessibilitySize {
                    WeatherArtwork(condition: weather?.code)
                        .frame(width: 149, height: 159)
                        .padding(.trailing, 10)
                        .offset(y: -14)
                }
            }
        }
        .clipShape(.rect(cornerRadius: 26))
    }
}

private struct WeatherArtwork: View {
    let condition: Int?

    private var wet: Bool { condition.map { $0 >= 51 } ?? false }

    var body: some View {
        ZStack {
            Circle()
                .stroke(.white.opacity(0.65), lineWidth: 1)
                .frame(width: 129, height: 129)
            Circle()
                .trim(from: 0.1, to: 0.42)
                .stroke(.white.opacity(0.85), style: StrokeStyle(lineWidth: 2, lineCap: .round, dash: [3, 5]))
                .frame(width: 143, height: 143)
                .rotationEffect(.degrees(80))
            if condition == 0 {
                Image(systemName: "sun.max.fill")
                    .font(.system(size: 85))
                    .foregroundStyle(Color(hex: 0xFFD58D))
            } else {
                Circle()
                    .fill([1, 2].contains(condition ?? -1) ? Color(hex: 0xFFD58D) : Color(hex: 0xABCBE6))
                    .frame(width: 69, height: 69)
                    .offset(x: 29, y: -27)
                Image(systemName: "cloud.fill")
                    .font(.system(size: 86, weight: .regular))
                    .foregroundStyle(
                        LinearGradient(colors: [.white, Color(hex: 0xB4D3EC)], startPoint: .top, endPoint: .bottomTrailing)
                    )
                    .offset(x: -11, y: 13)
            }
            if wet {
                Image(systemName: condition.map { (71...77).contains($0) || [85, 86].contains($0) } ?? false ? "snowflake" : "drop.fill")
                    .font(.title3.bold())
                    .foregroundStyle(Color(hex: 0x225B8C))
                    .offset(x: 5, y: 59)
            }
        }
        .accessibilityHidden(true)
    }
}

struct HourlyRow: View {
    @Environment(\.colorScheme) private var colorScheme
    let day: WeatherDay
    let forecast: Forecast

    var body: some View {
        ScrollViewReader { reader in
            ScrollView(.horizontal) {
                LazyHStack(alignment: .top, spacing: 8) {
                    ForEach(day.hours) { hour in
                        VStack(spacing: 10) {
                            Text(forecast.formatted(hour.time, "HH:mm"))
                                .font(.caption.monospacedDigit().weight(.medium))
                            Image(systemName: hour.symbol)
                                .foregroundStyle(symbolTint(hour))
                                .font(.title3)
                            Text(temperatureLabel(hour.temperature))
                                .font(.headline.monospacedDigit())
                            Text(hour.probability.map { "\($0)%" } ?? "—")
                                .font(.caption.monospacedDigit())
                                .foregroundStyle(.secondary)
                        }
                        .padding(.horizontal, 6)
                        .padding(.vertical, 12)
                        .frame(minWidth: 61)
                        .background(alignment: .trailing) {
                            Rectangle()
                                .fill(.quaternary)
                                .frame(width: 1)
                        }
                        .accessibilityElement(children: .ignore)
                        .accessibilityLabel(hourLabel(hour))
                        .id(hour.id)
                    }
                }
                .padding(.horizontal, 10)
            }
            .task {
                if let morning = day.hours.first(where: { forecast.calendar.component(.hour, from: $0.time) >= 8 }) {
                    reader.scrollTo(morning.id, anchor: .leading)
                }
            }
        }
        .background(colorScheme == .dark ? Color(hex: 0x1C3349) : .white, in: .rect(cornerRadius: 18))
    }

    private func symbolTint(_ hour: WeatherHour) -> Color {
        switch hour.code {
        case 0, 1, 2: Color(hex: colorScheme == .dark ? 0xFFC668 : 0xA65C12)
        default: Color(hex: colorScheme == .dark ? 0x93C9ED : 0x225B8C)
        }
    }

    private func hourLabel(_ hour: WeatherHour) -> String {
        let time = forecast.formatted(hour.time, "HH:mm")
        let probability = hour.probability.map { "осадки \($0) процентов" } ?? "вероятность осадков неизвестна"
        return "\(time), \(hour.condition), \(temperatureLabel(hour.temperature)), \(probability)"
    }
}
