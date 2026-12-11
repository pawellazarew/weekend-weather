import Foundation

struct City: Identifiable {
    let id: String
    let name: String
    let latitude: Double
    let longitude: Double

    static let kazan = City(id: "kazan", name: "Казань", latitude: 55.79, longitude: 49.12)
    static let all = [
        kazan,
        City(id: "moscow", name: "Москва", latitude: 55.75, longitude: 37.62),
        City(id: "petersburg", name: "Санкт-Петербург", latitude: 59.94, longitude: 30.31),
        City(id: "nizhny", name: "Нижний Новгород", latitude: 56.33, longitude: 44.00),
        City(id: "ekaterinburg", name: "Екатеринбург", latitude: 56.84, longitude: 60.61),
        City(id: "sochi", name: "Сочи", latitude: 43.60, longitude: 39.73),
        City(id: "novosibirsk", name: "Новосибирск", latitude: 55.04, longitude: 82.92),
        City(id: "vladivostok", name: "Владивосток", latitude: 43.12, longitude: 131.89)
    ]
}

struct WeatherHour: Codable, Identifiable {
    let time: Date
    let temperature: Double?
    let probability: Int?
    let code: Int?
    var id: Date { time }

    var symbol: String {
        switch code ?? -1 {
        case 0: "sun.max.fill"
        case 1, 2: "cloud.sun.fill"
        case 3: "cloud.fill"
        case 45, 48: "cloud.fog.fill"
        case 71...77, 85, 86: "cloud.snow.fill"
        case 95...99: "cloud.bolt.rain.fill"
        case 51...69, 80...82: "cloud.rain.fill"
        default: "questionmark.circle"
        }
    }

    var condition: String {
        switch code ?? -1 {
        case 0: "Ясно"
        case 1, 2: "Переменная облачность"
        case 3: "Пасмурно"
        case 45, 48: "Туман"
        case 71...77, 85, 86: "Снег"
        case 95...99: "Гроза"
        case 51...69, 80...82: "Дождь"
        default: "Условия неизвестны"
        }
    }
}

struct WeatherDay: Codable {
    let date: Date
    let hours: [WeatherHour]

    func midday(calendar: Calendar) -> WeatherHour? {
        hours.filter { $0.temperature != nil }.min { first, second in
            abs(calendar.component(.hour, from: first.time) - 12) <
            abs(calendar.component(.hour, from: second.time) - 12)
        }
    }
}

struct Forecast: Codable {
    let zone: String
    let updated: Date
    let days: [WeatherDay]

    var calendar: Calendar { Self.calendar(zone: zone) }

    static func calendar(zone: String) -> Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: zone) ?? .gmt
        calendar.locale = Locale(identifier: "ru_RU")
        return calendar
    }

    static func weekend(from date: Date, calendar: Calendar) -> Date {
        let weekday = calendar.component(.weekday, from: date)
        let offset = weekday == 1 ? -1 : 7 - weekday
        return calendar.date(byAdding: .day, value: offset, to: calendar.startOfDay(for: date)) ?? date
    }

    func formatted(_ date: Date, _ format: String) -> String {
        let formatter = DateFormatter()
        formatter.calendar = calendar
        formatter.locale = Locale(identifier: "ru_RU")
        formatter.timeZone = calendar.timeZone
        formatter.dateFormat = format
        return formatter.string(from: date)
    }

    static var example: Self {
        let zone = "Europe/Moscow"
        let calendar = calendar(zone: zone)
        let now = Date()
        let saturday = weekend(from: now, calendar: calendar)
        let days = (0...1).compactMap { index -> WeatherDay? in
            guard let date = calendar.date(byAdding: .day, value: index, to: saturday) else { return nil }
            let hours = (0..<24).compactMap { hour -> WeatherHour? in
                guard let time = calendar.date(byAdding: .hour, value: hour, to: date) else { return nil }
                let amplitude = max(0, 7 - abs(hour - 14))
                let precipitation = (15...19).contains(hour) ? 76 : (hour < 8 ? 12 : 22)
                return WeatherHour(
                    time: time,
                    temperature: Double(-9 + amplitude - index * 2),
                    probability: max(0, precipitation - index * 14),
                    code: hour >= 15 && hour <= 19 ? 73 : (hour < 8 ? 3 : 2)
                )
            }
            return WeatherDay(date: date, hours: hours)
        }
        return Self(zone: zone, updated: now, days: days)
    }
}

func temperatureLabel(_ value: Double?) -> String {
    guard let value else { return "—" }
    return String(Int(value.rounded())).replacingOccurrences(of: "-", with: "−") + "°"
}
