package hu.unideb.autoszerviz.model;

import hu.unideb.autoszerviz.entity.*;
import hu.unideb.autoszerviz.repository.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

@Configuration
public class DemoData {

  @Bean
  CommandLineRunner seed(
      UserRepository users,
      BrandRepository brands,
      VehicleModelRepository models,
      VehicleRepository vehicles,
      ServiceTypeRepository services,
      TicketRepository tickets,
      BCryptPasswordEncoder encoder) {
    return args -> {
      // 1. Pontosan 2 ügyfél és 2 szerelő, érvényes email formátummal (nincs Admin, nincs MechanicProfile)
      User customer1 = users.findByEmailIgnoreCase("ugyfel1@auto.hu").orElseGet(User::new);
      customer1.setFullName("Nagy Péter");
      customer1.setEmail("ugyfel1@auto.hu");
      customer1.setRole(Role.CUSTOMER);
      customer1.setActive(true);
      if (customer1.getPasswordHash() == null || !customer1.getPasswordHash().startsWith("$2")) {
        customer1.setPasswordHash(encoder.encode("ugyfel"));
      }
      users.save(customer1);

      User customer2 = users.findByEmailIgnoreCase("ugyfel2@auto.hu").orElseGet(User::new);
      customer2.setFullName("Szabó Eszter");
      customer2.setEmail("ugyfel2@auto.hu");
      customer2.setRole(Role.CUSTOMER);
      customer2.setActive(true);
      if (customer2.getPasswordHash() == null || !customer2.getPasswordHash().startsWith("$2")) {
        customer2.setPasswordHash(encoder.encode("ugyfel"));
      }
      users.save(customer2);

      User mechanic1 = users.findByEmailIgnoreCase("szerelo1@auto.hu").orElseGet(User::new);
      mechanic1.setFullName("Kovács Gábor");
      mechanic1.setEmail("szerelo1@auto.hu");
      mechanic1.setRole(Role.MECHANIC);
      mechanic1.setActive(true);
      if (mechanic1.getPasswordHash() == null || !mechanic1.getPasswordHash().startsWith("$2")) {
        mechanic1.setPasswordHash(encoder.encode("admin"));
      }
      users.save(mechanic1);

      User mechanic2 = users.findByEmailIgnoreCase("szerelo2@auto.hu").orElseGet(User::new);
      mechanic2.setFullName("Tóth László");
      mechanic2.setEmail("szerelo2@auto.hu");
      mechanic2.setRole(Role.MECHANIC);
      mechanic2.setActive(true);
      if (mechanic2.getPasswordHash() == null || !mechanic2.getPasswordHash().startsWith("$2")) {
        mechanic2.setPasswordHash(encoder.encode("admin"));
      }
      users.save(mechanic2);

      // 2. Autómárkák valós származási országgal/régióval
      if (brands.count() == 0) {
        String[][] data = {
          {"Audi", "Németország"},
          {"BMW", "Németország"},
          {"Ford", "USA"},
          {"Honda", "Japán"},
          {"Mercedes-Benz", "Németország"},
          {"Opel", "Németország"},
          {"Peugeot", "Franciaország"},
          {"Renault", "Franciaország"},
          {"Skoda", "Csehország"},
          {"Suzuki", "Japán"},
          {"Toyota", "Japán"},
          {"Volkswagen", "Németország"}
        };
        for (String[] x : data) {
          Brand b = new Brand();
          b.setName(x[0]);
          b.setOriginRegion(x[1]);
          brands.save(b);
        }
      }

      // 3. Modellek: név külön, engineType külön, üzemanyag magyarul
      if (models.count() == 0) {
        for (Brand b : brands.findAll()) {
          switch (b.getName()) {
            case "Audi" -> {
              saveModel(models, b, "A3", "1.6 TDI", "Dízel");
              saveModel(models, b, "A4", "2.0 TDI", "Dízel");
              saveModel(models, b, "A6", "3.0 TDI Quattro", "Dízel");
              saveModel(models, b, "Q5", "2.0 TFSI", "Benzin");
            }
            case "BMW" -> {
              saveModel(models, b, "3 Series", "2.0d (320d)", "Dízel");
              saveModel(models, b, "3 Series", "2.0i (330i)", "Benzin");
              saveModel(models, b, "5 Series", "3.0d (530d)", "Dízel");
            }
            case "Ford" -> {
              saveModel(models, b, "Focus", "1.0 EcoBoost", "Benzin");
              saveModel(models, b, "Mondeo", "2.0 TDCi", "Dízel");
              saveModel(models, b, "Fiesta", "1.25 Duratec", "Benzin");
            }
            case "Honda" -> {
              saveModel(models, b, "Civic", "1.4 i-VTEC", "Benzin");
              saveModel(models, b, "Civic", "1.8 i-VTEC", "Benzin");
              saveModel(models, b, "Accord", "2.2 i-DTEC", "Dízel");
            }
            case "Mercedes-Benz" -> {
              saveModel(models, b, "C-Class", "2.2 CDI (C 220 d)", "Dízel");
              saveModel(models, b, "E-Class", "3.0 CDI (E 350 CDI)", "Dízel");
              saveModel(models, b, "A-Class", "1.6 (A 180)", "Benzin");
            }
            case "Opel" -> {
              saveModel(models, b, "Astra", "1.4 Turbo", "Benzin");
              saveModel(models, b, "Insignia", "2.0 CDTI", "Dízel");
              saveModel(models, b, "Corsa", "1.2", "Benzin");
            }
            case "Peugeot" -> {
              saveModel(models, b, "308", "1.6 HDi", "Dízel");
              saveModel(models, b, "508", "2.0 HDi", "Dízel");
              saveModel(models, b, "208", "1.2 PureTech", "Benzin");
            }
            case "Renault" -> {
              saveModel(models, b, "Clio", "0.9 TCe", "Benzin");
              saveModel(models, b, "Megane", "1.5 dCi", "Dízel");
              saveModel(models, b, "Captur", "1.3 TCe", "Benzin");
            }
            case "Skoda" -> {
              saveModel(models, b, "Octavia", "1.6 CR TDI", "Dízel");
              saveModel(models, b, "Octavia", "2.0 TDI RS", "Dízel");
              saveModel(models, b, "Fabia", "1.2 TSI", "Benzin");
            }
            case "Suzuki" -> {
              saveModel(models, b, "Swift", "1.2 Dualjet", "Benzin");
              saveModel(models, b, "Vitara", "1.4 Boosterjet Hybrid", "Hibrid");
              saveModel(models, b, "SX4 S-Cross", "1.6", "Benzin");
            }
            case "Toyota" -> {
              saveModel(models, b, "Corolla", "1.8 Hybrid", "Hibrid");
              saveModel(models, b, "Yaris", "1.5 Hybrid", "Hibrid");
              saveModel(models, b, "RAV4", "2.5 Hybrid AWD", "Hibrid");
            }
            case "Volkswagen" -> {
              saveModel(models, b, "Golf", "1.4 TSI", "Benzin");
              saveModel(models, b, "Golf", "2.0 TDI", "Dízel");
              saveModel(models, b, "Passat", "2.0 TDI", "Dízel");
            }
          }
        }
      }

      // 4. Szervizszolgáltatások
      if (services.count() == 0) {
        String[][] data = {
          {"Olajcsere", "Motorolaj és olajszűrő cseréje, folyadékszintek ellenőrzése", "45"},
          {"Rutinvizsgálat", "Általános műszaki állapotfelmérés, fékpad, futómű ellenőrzés", "60"},
          {"Fékrendszer szerviz", "Fékbetétek és féktárcsák kopásának ellenőrzése és cseréje", "90"},
          {"Műszaki vizsga felkészítés", "Teljes körű átvizsgálás és felkészítés hatósági műszaki vizsgára", "120"},
          {"Klímaszerviz", "Ózonos utastér-fertőtlenítés, hűtőközeg ellenőrzése és rátöltés", "60"},
          {"Futómű beállítás", "3D lézeres futómű geometria ellenőrzés és finomhangolás", "60"},
          {"Vezérléscsere", "Vezérműszíj / vezérműlánc készlet és vízpumpa cseréje", "180"},
          {"Hibakód olvasás és diagnosztika", "Teljes fedélzeti számítógépes diagnosztika és hibafeltárás", "30"}
        };
        for (String[] x : data) {
          ServiceType s = new ServiceType();
          s.setName(x[0]);
          s.setDescription(x[1]);
          s.setDurationMinutes(Integer.parseInt(x[2]));
          services.save(s);
        }
      }

      // 5. Ügyfelek járművei (mindkét ügyfélnek 2-2 autó)
      if (vehicles.count() == 0) {
        Brand vw = findBrand(brands, "Volkswagen");
        VehicleModel golf = findModel(models, vw.getId(), "Golf", "2.0 TDI");
        Vehicle v1 = new Vehicle();
        v1.setOwner(customer1);
        v1.setBrand(vw);
        v1.setModel(golf);
        v1.setYear(2018);
        v1.setFuel("Dízel");
        v1.setEngine("2.0 TDI");
        v1.setLicensePlate("ABC-123");
        vehicles.save(v1);

        Brand honda = findBrand(brands, "Honda");
        VehicleModel civic = findModel(models, honda.getId(), "Civic", "1.8 i-VTEC");
        Vehicle v2 = new Vehicle();
        v2.setOwner(customer1);
        v2.setBrand(honda);
        v2.setModel(civic);
        v2.setYear(2016);
        v2.setFuel("Benzin");
        v2.setEngine("1.8 i-VTEC");
        v2.setLicensePlate("KLM-456");
        vehicles.save(v2);

        Brand toyota = findBrand(brands, "Toyota");
        VehicleModel corolla = findModel(models, toyota.getId(), "Corolla", "1.8 Hybrid");
        Vehicle v3 = new Vehicle();
        v3.setOwner(customer2);
        v3.setBrand(toyota);
        v3.setModel(corolla);
        v3.setYear(2021);
        v3.setFuel("Hibrid");
        v3.setEngine("1.8 Hybrid");
        v3.setLicensePlate("XYZ-789");
        vehicles.save(v3);

        Brand skoda = findBrand(brands, "Skoda");
        VehicleModel octavia = findModel(models, skoda.getId(), "Octavia", "1.6 CR TDI");
        Vehicle v4 = new Vehicle();
        v4.setOwner(customer2);
        v4.setBrand(skoda);
        v4.setModel(octavia);
        v4.setYear(2019);
        v4.setFuel("Dízel");
        v4.setEngine("1.6 CR TDI");
        v4.setLicensePlate("PQR-321");
        vehicles.save(v4);
      }

      // 6. Mind a 8 TicketStatus-ból 1-1 példány 2 kijelölt munkanapra (8:00-16:00 között)
      if (tickets.count() == 0) {
        var c1Vehicles = vehicles.findByOwnerIdAndActiveTrueOrderByIdDesc(customer1.getId());
        var c2Vehicles = vehicles.findByOwnerIdAndActiveTrueOrderByIdDesc(customer2.getId());
        Vehicle vC1A = c1Vehicles.get(0);
        Vehicle vC1B = c1Vehicles.get(c1Vehicles.size() - 1);
        Vehicle vC2A = c2Vehicles.get(0);
        Vehicle vC2B = c2Vehicles.get(c2Vehicles.size() - 1);

        ServiceType olajcsere = findService(services, "Olajcsere");
        ServiceType fek = findService(services, "Fékrendszer szerviz");
        ServiceType rutin = findService(services, "Rutinvizsgálat");
        ServiceType klima = findService(services, "Klímaszerviz");
        ServiceType diag = findService(services, "Hibakód olvasás és diagnosztika");
        ServiceType futomu = findService(services, "Futómű beállítás");
        ServiceType muszaki = findService(services, "Műszaki vizsga felkészítés");
        ServiceType vezerles = findService(services, "Vezérléscsere");

        // 1. kijelölt munkanap és 2. kijelölt munkanap
        LocalDate day1 = nextWorkday(LocalDate.now().plusDays(2));
        LocalDate day2 = nextWorkday(day1.plusDays(1));

        // 1) PENDING - Ügyfél 1, hozzárendelt szerelő NÉLKÜL (1. nap, 08:00)
        tickets.save(createTicket(customer1, vC1A, olajcsere, null, TicketStatus.PENDING,
            day1.atTime(8, 0), "Időszakos olajcsere és szűrők cseréje", null));

        // 2) ACCEPTED - Ügyfél 2, 1. szerelőhöz rendelve (1. nap, 08:00)
        tickets.save(createTicket(customer2, vC2A, fek, mechanic1, TicketStatus.ACCEPTED,
            day1.atTime(8, 0), "Első fékbetétek kopásjelzője világít", null));

        // 3) IN_PROGRESS - Ügyfél 1, 2. szerelőhöz rendelve (1. nap, 10:00)
        tickets.save(createTicket(customer1, vC1B, rutin, mechanic2, TicketStatus.IN_PROGRESS,
            day1.atTime(10, 0), "Hosszabb külföldi út előtti átvizsgálás", null));

        // 4) WAITING_FOR_PARTS - Ügyfél 2, 1. szerelőhöz rendelve (1. nap, 12:00)
        tickets.save(createTicket(customer2, vC2B, vezerles, mechanic1, TicketStatus.WAITING_FOR_PARTS,
            day1.atTime(12, 0), "Vezérléscsere - vízpumpa alkatrészre várva", null));

        // 5) AWAITING_CUSTOMER - Ügyfél 1, 2. szerelőhöz rendelve (2. nap, 08:00)
        tickets.save(createTicket(customer1, vC1A, futomu, mechanic2, TicketStatus.AWAITING_CUSTOMER,
            day2.atTime(8, 0), "Futómű beállítás - gömbfej csere jóváhagyásra vár", null));

        // 6) RESOLVED - Ügyfél 2, 1. szerelőhöz rendelve (2. nap, 10:00)
        tickets.save(createTicket(customer2, vC2A, klima, mechanic1, TicketStatus.RESOLVED,
            day2.atTime(10, 0), "Klíma fertőtlenítés és gáztöltés elkészült", day2.atTime(11, 0)));

        // 7) CANCELLED - Ügyfél 1, hozzárendelt szerelő NÉLKÜL (2. nap, 12:00)
        tickets.save(createTicket(customer1, vC1B, diag, null, TicketStatus.CANCELLED,
            day2.atTime(12, 0), "Motorhiba lámpa kiolvasás (ügyfél lemondta)", day2.atTime(12, 30)));

        // 8) COMPLAINT - Ügyfél 2, 2. szerelőhöz rendelve (2. nap, 13:00)
        tickets.save(createTicket(customer2, vC2B, muszaki, mechanic2, TicketStatus.COMPLAINT,
            day2.atTime(13, 0), "Műszaki vizsga felkészítés utáni utólagos észrevétel", null));
      }
    };
  }

  private void saveModel(
      VehicleModelRepository repo, Brand brand, String name, String engineType, String fuelType) {
    VehicleModel m = new VehicleModel();
    m.setBrand(brand);
    m.setName(name);
    m.setEngineType(engineType);
    m.setFuelType(fuelType);
    repo.save(m);
  }

  private Ticket createTicket(
      User customer,
      Vehicle vehicle,
      ServiceType serviceType,
      User mechanic,
      TicketStatus status,
      LocalDateTime startAt,
      String description,
      LocalDateTime closedAt) {
    Ticket t = new Ticket();
    t.setCustomer(customer);
    t.setVehicle(vehicle);
    t.setServiceType(serviceType);
    t.setMechanic(mechanic);
    t.setStatus(status);
    t.setStartAt(startAt);
    t.setEndAt(startAt.plusMinutes(serviceType.getDurationMinutes()));
    t.setDescription(description);
    t.setClosedAt(closedAt);
    return t;
  }

  private Brand findBrand(BrandRepository repo, String name) {
    return repo.findAll().stream()
        .filter(b -> b.getName().equalsIgnoreCase(name))
        .findFirst()
        .orElseThrow();
  }

  private VehicleModel findModel(
      VehicleModelRepository repo, Long brandId, String name, String engineType) {
    return repo.findByBrandIdAndActiveTrueOrderByName(brandId).stream()
        .filter(
            m ->
                m.getName().equalsIgnoreCase(name)
                    && m.getEngineType() != null
                    && m.getEngineType().equalsIgnoreCase(engineType))
        .findFirst()
        .orElseThrow();
  }

  private ServiceType findService(ServiceTypeRepository repo, String name) {
    return repo.findByActiveTrueOrderByName().stream()
        .filter(s -> s.getName().equalsIgnoreCase(name))
        .findFirst()
        .orElseThrow();
  }

  private LocalDate nextWorkday(LocalDate date) {
    LocalDate d = date;
    while (d.getDayOfWeek().getValue() > 5) {
      d = d.plusDays(1);
    }
    return d;
  }
}