import SwiftUI

struct WeatherView: View {
    @State private var model = WeatherModel()
    @State private var pickingCity = false
    @Environment(\.colorScheme) private var colorScheme

    private var background: Color { colorScheme == .dark ? Color(hex: 0x101E2D) : Color(hex: 0xEEF4FA) }
    private var ink: Color { colorScheme == .dark ? Color(hex: 0xEDF6FF) : Color(hex: 0x17304A) }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 18) {
                    if let forecast = model.forecast, forecast.days.indices.contains(model.day) {
                        forecastView(forecast)
                    } else {
                        emptyView
                    }
                }
                .padding(.horizontal, 20)
                .padding(.vertical, 16)
                .frame(maxWidth: 620)
                .frame(maxWidth: .infinity)
                .foregroundStyle(ink)
            }
            .background(background.ignoresSafeArea())
            .navigationTitle("На выходные")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    Button("Выбрать город", systemImage: "location") { pickingCity = true }
                        .labelStyle(.iconOnly)
                }
            }
            .sheet(isPresented: $pickingCity) {
                CityPicker(currentID: model.demo ? nil : model.city.id) { city in
                    pickingCity = false
                    Task { await model.select(city) }
                } showExample: {
                    pickingCity = false
                    model.showExample()
                }
            }
            .refreshable { await model.load() }
        }
        .tint(colorScheme == .dark ? Color(hex: 0x8EC5F0) : Color(hex: 0x225B8C))
        .task { await model.load() }
    }

    private func forecastView(_ forecast: Forecast) -> some View {
        let day = forecast.days[model.day]
        let cityName = model.demo ? City.kazan.name : model.city.name
        let peak = day.hours.compactMap(\.probability).max()

        return VStack(alignment: .leading, spacing: 16) {
            if model.demo {
                Label("Пример прогноза", systemImage: "eye")
                    .font(.subheadline.weight(.semibold))
            }
            WeatherHero(city: cityName, forecast: forecast, day: day)
            Picker("День", selection: $model.day) {
                Text("Суббота").tag(0)
                Text("Воскресенье").tag(1)
            }
            .pickerStyle(.segmented)
            .padding(.vertical, 3)

            VStack(alignment: .leading, spacing: 8) {
                Text("По часам")
                    .font(.title3.bold())
                    .accessibilityAddTraits(.isHeader)
                if let peak {
                    Label("Вероятность осадков до \(peak)%", systemImage: "drop")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                }
            }

            HourlyRow(day: day, forecast: forecast)
                .id(day.date)
            if !model.demo {
                liveFooter(forecast)
            }
        }
    }

    private func liveFooter(_ forecast: Forecast) -> some View {
        let updated = forecast.formatted(forecast.updated, "d MMM, HH:mm")

        return VStack(alignment: .leading, spacing: 6) {
            if model.failed {
                Text("Связи нет. Показан сохранённый прогноз.")
                    .font(.footnote.weight(.semibold))
            }
            HStack(alignment: .firstTextBaseline, spacing: 10) {
                Text("Обновлено \(updated)")
                    .font(.footnote)
                    .foregroundStyle(.secondary)
                Spacer(minLength: 0)
                if model.loading {
                    ProgressView().accessibilityLabel("Обновление")
                } else {
                    Button("Обновить") { Task { await model.load() } }
                        .font(.footnote.weight(.semibold))
                        .frame(minHeight: 44)
                }
            }
            Link("Данные Open-Meteo · CC BY 4.0", destination: URL(string: "https://open-meteo.com/")!)
                .font(.footnote)
                .frame(minHeight: 44)
        }
    }

    private var emptyView: some View {
        VStack(spacing: 16) {
            Image(systemName: model.failed ? "cloud.slash" : "cloud.sun")
                .font(.system(size: 48, weight: .light))
                .accessibilityHidden(true)
            Text(model.city.name).font(.title2.bold())
            if model.failed {
                Text("Не удалось загрузить прогноз")
                    .font(.headline)
                Button("Повторить") { Task { await model.load() } }.buttonStyle(.borderedProminent)
                Button("Посмотреть пример", action: model.showExample)
                    .frame(minHeight: 44)
            } else {
                ProgressView()
                Text("Загружаем прогноз").font(.subheadline)
            }
        }
        .multilineTextAlignment(.center)
        .padding(32)
        .frame(maxWidth: .infinity, minHeight: 365)
    }
}

private struct CityPicker: View {
    @Environment(\.dismiss) private var dismiss
    @State private var search = ""
    let currentID: String?
    let select: (City) -> Void
    let showExample: () -> Void

    private var matches: [City] {
        let input = search.trimmingCharacters(in: .whitespacesAndNewlines)
        return input.isEmpty ? City.all : City.all.filter { $0.name.localizedCaseInsensitiveContains(input) }
    }

    var body: some View {
        NavigationStack {
            List {
                ForEach(matches) { city in
                    Button {
                        select(city)
                    } label: {
                        HStack {
                            Text(city.name)
                            Spacer()
                            if city.id == currentID {
                                Image(systemName: "checkmark").accessibilityHidden(true)
                            }
                        }
                    }
                    .accessibilityAddTraits(city.id == currentID ? [.isSelected] : [])
                }
                if matches.isEmpty {
                    ContentUnavailableView.search(text: search)
                }
                if search.isEmpty {
                    Section {
                        Button("Посмотреть пример", systemImage: "eye", action: showExample)
                    }
                }
            }
            .navigationTitle("Выбор города")
            .searchable(text: $search, placement: .navigationBarDrawer(displayMode: .always), prompt: "Название города")
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Закрыть") { dismiss() }
                }
            }
        }
    }
}

extension Color {
    init(hex: UInt32) {
        self.init(
            red: Double((hex >> 16) & 255) / 255,
            green: Double((hex >> 8) & 255) / 255,
            blue: Double(hex & 255) / 255
        )
    }
}
