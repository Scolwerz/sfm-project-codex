package hu.unideb.autoszerviz.model;

import hu.unideb.autoszerviz.entity.*;
import hu.unideb.autoszerviz.repository.*;
import java.time.*;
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
      User customer = users.findByEmailIgnoreCase("ugyfel@auto.hu").orElseGet(User::new);
      customer.setFullName("Teszt Ügyfél");
      customer.setEmail("ugyfel@auto.hu");
      customer.setRole(Role.CUSTOMER);
      customer.setActive(true);
      if (customer.getPasswordHash() == null || !customer.getPasswordHash().startsWith("$2"))
        customer.setPasswordHash(encoder.encode("ugyfel"));
      users.save(customer);

      User mechanic2 = users.findByEmailIgnoreCase("admin@admin.hu").orElseGet(User::new);
      mechanic2.setFullName("Autószerelő Admin222");
      mechanic2.setEmail("admin@admin.hu");
      mechanic2.setRole(Role.MECHANIC);
      mechanic2.setActive(true);
      if (mechanic2.getPasswordHash() == null || !mechanic2.getPasswordHash().startsWith("$2"))
        mechanic2.setPasswordHash(encoder.encode("admin"));
      users.save(mechanic2);

      if (brands.count() == 0) {
        String[][] data = {
          {"Audi", "Németország"},
          {"BMW", "Németország"},
          {"Ford", "Egyesült Királyság"},
          {"Honda", "Japán"},
          {"Mercedes-Benz", "Németország"},
          {"Peugeot", "Franciaország"},
          {"Renault", "Franciaország"},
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
      if (models.count() == 0)
        for (Brand b : brands.findAll()) {
          String model =
              switch (b.getName()) {
                case "Toyota" -> "Corolla";
                case "Volkswagen" -> "Golf";
                case "BMW" -> "3 Series";
                case "Audi" -> "A4";
                case "Ford" -> "Focus";
                case "Honda" -> "Civic";
                case "Suzuki" -> "Swift";
                case "Peugeot" -> "308";
                case "Renault" -> "Clio";
                default -> "C-Class";
              };
          VehicleModel m = new VehicleModel();
          m.setBrand(b);
          m.setName(model);
          m.setFuelType("PETROL");
          models.save(m);
        }
      if (services.count() == 0) {
        String[][] data = {
          {"Olajcsere", "Olaj és szűrők cseréje", "45"},
          {"Rutinvizsgálat", "Általános állapotfelmérés", "60"},
          {"Fékrendszer szerviz", "Fékek ellenőrzése és javítása", "90"},
          {"Műszaki vizsga felkészítés", "Átvizsgálás és felkészítés", "120"},
          {"Klímaszerviz", "Klíma ellenőrzés és töltés", "60"},
          {"Futómű beállítás", "Futómű geometria ellenőrzés", "60"}
        };
        for (String[] x : data) {
          ServiceType s = new ServiceType();
          s.setName(x[0]);
          s.setDescription(x[1]);
          s.setDurationMinutes(Integer.parseInt(x[2]));
          services.save(s);
        }
      }
      if (vehicles.findByOwnerIdAndActiveTrueOrderByIdDesc(customer.getId()).isEmpty()) {
        Brand brand =
            brands.findAll().stream()
                .filter(b -> b.getName().equals("Volkswagen"))
                .findFirst()
                .orElse(brands.findAll().get(0));
        VehicleModel model = models.findByBrandIdAndActiveTrueOrderByName(brand.getId()).get(0);
        Vehicle v = new Vehicle();
        v.setOwner(customer);
        v.setBrand(brand);
        v.setModel(model);
        v.setYear(2018);
        v.setFuel("Dízel");
        v.setEngine("2.0 TDI");
        v.setLicensePlate("ABC-123");
        vehicles.save(v);
      }
      if (tickets.count() == 0) {
        Vehicle v = vehicles.findByOwnerIdAndActiveTrueOrderByIdDesc(customer.getId()).get(0);
        ServiceType service =
            services.findByActiveTrueOrderByName().stream()
                .filter(x -> x.getName().equals("Olajcsere"))
                .findFirst()
                .orElse(services.findByActiveTrueOrderByName().get(0));
        LocalDate day = LocalDate.now().plusDays(2);
        while (day.getDayOfWeek().getValue() > 5) day = day.plusDays(1);
        Ticket t = new Ticket();
        t.setCustomer(customer);
        t.setVehicle(v);
        t.setServiceType(service);
        t.setStartAt(day.atTime(10, 0));
        t.setEndAt(t.getStartAt().plusMinutes(service.getDurationMinutes()));
        t.setDescription("Olajcsere és általános átvizsgálás");
        tickets.save(t);
      }
    };
  }
}
