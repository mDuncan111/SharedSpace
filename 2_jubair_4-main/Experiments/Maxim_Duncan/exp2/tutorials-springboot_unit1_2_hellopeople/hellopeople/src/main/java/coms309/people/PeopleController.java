package coms309.people;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * REST Controller to manage Person objects.
 * Supports CRUDL operations with an in-memory HashMap.
 *
 * @author Max
 */
@RestController
@RequestMapping("/api/people")
public class PeopleController {

    private final Map<String, Person> peopleDb = new HashMap<>();

    // LIST all people
    @GetMapping
    public List<Person> getAllPeople() {
        return new ArrayList<>(peopleDb.values());
    }

    // CREATE a new person
    @PostMapping
    public ResponseEntity<String> createPerson(@RequestBody Person person) {
        peopleDb.put(person.getId(), person);
        return ResponseEntity.ok("Person created with ID: " + person.getId());
    }

    // READ a person by ID
    @GetMapping("/{id}")
    public ResponseEntity<Person> getPersonById(@PathVariable String id) {
        Person person = peopleDb.get(id);
        if (person == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(person);
    }

    // SEARCH people by city
    @GetMapping("/search")
    public List<Person> searchByCity(@RequestParam("city") String city) {
        List<Person> result = new ArrayList<>();
        for (Person p : peopleDb.values()) {
            if (p.getCity().equalsIgnoreCase(city)) {
                result.add(p);
            }
        }
        return result;
    }

    // UPDATE a person
    @PutMapping("/{id}")
    public ResponseEntity<Person> updatePerson(@PathVariable String id, @RequestBody Person updated) {
        if (!peopleDb.containsKey(id)) {
            return ResponseEntity.notFound().build();
        }
        updated.setFirstName(updated.getFirstName());
        updated.setLastName(updated.getLastName());
        updated.setCity(updated.getCity());
        updated.setPhoneNumber(updated.getPhoneNumber());
        peopleDb.put(id, updated);
        return ResponseEntity.ok(updated);
    }

    // DELETE a person
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deletePerson(@PathVariable String id) {
        if (peopleDb.remove(id) == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok("Person with ID " + id + " deleted.");
    }
}
