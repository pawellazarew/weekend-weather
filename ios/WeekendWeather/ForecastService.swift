import Foundation

enum ForecastService {
    private struct Response: Decodable {
        let timezone: String
        let hourly: Hourly

        struct Hourly: Decodable {
            let time: [Double]
            let temperature_2m: [Double?]
            let precipitation_probability: [Int?]
            let weather_code: [Int?]
        }
    }

    static func forecast(for city: City) async throws -> Forecast {
        var endpoint = URLComponents()
        endpoint.scheme = "https"
        endpoint.host = "api.open-meteo.com"
        endpoint.path = "/v1/forecast"
        endpoint.queryItems = [
            .init(name: "latitude", value: String(city.latitude)),
            .init(name: "longitude", value: String(city.longitude)),
            .init(name: "timezone", value: "auto"),
            .init(name: "timeformat", value: "unixtime"),
            .init(name: "forecast_days", value: "8"),
            .init(name: "past_days", value: "1"),
            .init(name: "hourly", value: "temperature_2m,precipitation_probability,weather_code")
        ]
        guard let url = endpoint.url else { throw URLError(.badURL) }
        let request = URLRequest(url: url, cachePolicy: .reloadIgnoringLocalCacheData, timeoutInterval: 12)
        let (data, response) = try await URLSession.shared.data(for: request)
        guard (response as? HTTPURLResponse)?.statusCode == 200 else { throw URLError(.badServerResponse) }
        let result = try JSONDecoder().decode(Response.self, from: data)
        let now = Date()
        let calendar = Forecast.calendar(zone: result.timezone)
        let saturday = Forecast.weekend(from: now, calendar: calendar)
        let hourly = result.hourly
        guard [hourly.temperature_2m.count, hourly.precipitation_probability.count, hourly.weather_code.count]
            .allSatisfy({ $0 == hourly.time.count }) else { throw URLError(.cannotDecodeContentData) }
        let hours = hourly.time.indices.map { index in
            WeatherHour(
                time: Date(timeIntervalSince1970: hourly.time[index]),
                temperature: hourly.temperature_2m[index],
                probability: hourly.precipitation_probability[index],
                code: hourly.weather_code[index]
            )
        }
        let days = try (0...1).map { day -> WeatherDay in
            guard let date = calendar.date(byAdding: .day, value: day, to: saturday) else {
                throw URLError(.cannotDecodeContentData)
            }
            let items = hours.filter { calendar.isDate($0.time, inSameDayAs: date) }
            guard !items.isEmpty else { throw URLError(.cannotDecodeContentData) }
            return WeatherDay(date: date, hours: items)
        }
        return Forecast(zone: result.timezone, updated: now, days: days)
    }
}
