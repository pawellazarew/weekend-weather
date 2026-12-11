import Foundation
import Observation

@MainActor
@Observable
final class WeatherModel {
    private let defaults = UserDefaults.standard
    private var request: UUID?
    private(set) var city: City
    private(set) var forecast: Forecast?
    private(set) var demo = false
    private(set) var loading = false
    private(set) var failed = false
    var day = 0

    init() {
        let selected = UserDefaults.standard.string(forKey: "selectedCity")
        city = City.all.first { $0.id == selected } ?? .kazan
        forecast = storedForecast(for: city)
    }

    func select(_ city: City) async {
        self.city = city
        defaults.set(city.id, forKey: "selectedCity")
        demo = false
        day = 0
        forecast = storedForecast(for: city)
        await load()
    }

    func load() async {
        guard !demo else { return }
        let city = city
        let ticket = UUID()
        request = ticket
        loading = true
        failed = false
        defer {
            if ticket == request { loading = false }
        }
        do {
            let result = try await ForecastService.forecast(for: city)
            guard ticket == request, !Task.isCancelled else { return }
            if let data = try? JSONEncoder().encode(result) {
                defaults.set(data, forKey: "forecast.\(city.id)")
            }
            forecast = result
        } catch {
            if ticket == request && !Task.isCancelled { failed = true }
        }
    }

    func showExample() {
        request = nil
        demo = true
        failed = false
        loading = false
        day = 0
        forecast = .example
    }

    private func storedForecast(for city: City) -> Forecast? {
        guard let data = defaults.data(forKey: "forecast.\(city.id)") else { return nil }
        return try? JSONDecoder().decode(Forecast.self, from: data)
    }
}
