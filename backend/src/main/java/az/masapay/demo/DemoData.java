package az.masapay.demo;

import java.util.List;

/**
 * The demo restaurant's menu and floor. Dishes carry ingredients so the reservation allergy hints
 * work; prices are AZN. Tables are on a 0-100 grid per floor: M1-M6 in the hall on the first
 * floor, cabins K1-K5 on the second.
 */
final class DemoData {

	record Dish(String name, String description, String ingredients, String price) {
	}

	record Category(String name, List<Dish> dishes) {
	}

	record Place(String label, boolean cabin, int floor, String zone, String location, int seats, int x, int y,
			int w, int h) {
	}

	static final List<Category> MENU = List.of(
		new Category("Salatlar", List.of(
			new Dish("Paytaxt salatı", "Klassik toyuqlu salat, ev mayonezi ilə.",
				"toyuq, kartof, yumurta, xiyar turşusu, mayonez", "8.00"),
			new Dish("Qozlu badımcan salatı", "Közlənmiş badımcan, qoz və sarımsaq.",
				"badımcan, qoz, sarımsaq, göyərti", "9.00"),
			new Dish("Çoban salatı", "Təzə pomidor, xiyar və soğan, zeytun yağı ilə.",
				"pomidor, xiyar, soğan, göyərti, zeytun yağı", "6.50"))),
		new Category("İsti yeməklər", List.of(
			new Dish("Şah plov", "Lavaşa bükülmüş plov, quzu əti və şabalıdla.",
				"düyü, quzu əti, kərə yağı, şabalıd, lavaş, zəfəran", "22.00"),
			new Dish("Lülə kabab", "Kömür üstündə quzu lüləsi, soğan və sumaqla.",
				"quzu əti, soğan, sumaq, lavaş", "14.00"),
			new Dish("Toyuq şişlik", "Marinadlı toyuq tikələri, kömür üstündə.",
				"toyuq, soğan, istiot, sumaq", "12.00"))),
		new Category("Desertlər", List.of(
			new Dish("Paxlava", "Qozlu Bakı paxlavası, bal şərbəti ilə.", "qoz, bal, xəmir, kərə yağı", "5.00"),
			new Dish("Şəkərbura", "Qozlu içlik, nazik xəmir.", "un, qoz, şəkər, kərə yağı", "4.00"))),
		new Category("İçkilər", List.of(
			new Dish("Limonad", "Ev limonadı, nanə ilə.", "limon, nanə, şəkər, su", "4.00"),
			new Dish("Ayran", "Soyuq ayran.", "qatıq, su, duz", "2.50"),
			new Dish("Çay (dəm)", "Armudu stəkanda dəm çay, limonla.", "qara çay, limon", "3.00"))));

	static final List<Place> TABLES = List.of(
		new Place("M1", false, 1, "Pəncərə önü", "1-ci mərtəbə, pəncərə önü", 2, 8, 8, 14, 12),
		new Place("M2", false, 1, "Pəncərə önü", "1-ci mərtəbə, pəncərə önü", 2, 30, 8, 14, 12),
		new Place("M3", false, 1, "Qapı qarşısı", "1-ci mərtəbə, qapı qarşısı", 4, 8, 40, 18, 14),
		new Place("M4", false, 1, "Qapı qarşısı", "1-ci mərtəbə, qapı qarşısı", 4, 8, 66, 18, 14),
		new Place("M5", false, 1, "Zalın ortası", "1-ci mərtəbə, zalın ortası", 6, 44, 40, 22, 16),
		new Place("M6", false, 1, "Zalın ortası", "1-ci mərtəbə, zalın ortası", 6, 44, 66, 22, 16),
		new Place("K1", true, 2, "Sol tərəf", "2-ci mərtəbə, sol tərəf, 1-ci kabinet", 4, 6, 10, 18, 22),
		new Place("K2", true, 2, "Sol tərəf", "2-ci mərtəbə, sol tərəf, 2-ci kabinet", 4, 6, 40, 18, 22),
		new Place("K3", true, 2, "Sağ tərəf", "2-ci mərtəbə, sağ tərəf, 3-cü kabinet", 6, 72, 10, 20, 22),
		new Place("K4", true, 2, "Sağ tərəf", "2-ci mərtəbə, sağ tərəf, 4-cü kabinet", 6, 72, 40, 20, 22),
		new Place("K5", true, 2, "Sağ tərəf", "2-ci mərtəbə, sağ tərəf, 5-ci kabinet", 8, 72, 70, 20, 24));

	private DemoData() {
	}
}
