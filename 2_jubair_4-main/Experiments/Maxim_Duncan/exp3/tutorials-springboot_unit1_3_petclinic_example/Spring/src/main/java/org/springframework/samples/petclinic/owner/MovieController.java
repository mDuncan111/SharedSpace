/*
 * Copyright 2002-2013 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.springframework.samples.petclinic.movie;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/movies")
public class MovieController {

    @Autowired
    private MovieRepository movieRepository;

    // Create a new movie
    @PostMapping
    public String addMovie(@RequestBody Movie movie) {
        movieRepository.save(movie);
        return "New movie '" + movie.getTitle() + "' added!";
    }

    // Read all movies
    @GetMapping
    public List<Movie> getAllMovies() {
        return movieRepository.findAll();
    }

    // Read one movie by ID
    @GetMapping("/{id}")
    public Optional<Movie> getMovieById(@PathVariable int id) {
        return movieRepository.findById(id);
    }

    // Update a movie
    @PutMapping("/{id}")
    public String updateMovie(@PathVariable int id, @RequestBody Movie newMovie) {
        return movieRepository.findById(id).map(movie -> {
            movie.setTitle(newMovie.getTitle());
            movie.setDirector(newMovie.getDirector());
            movie.setReleaseYear(newMovie.getReleaseYear());
            movie.setGenre(newMovie.getGenre());
            movieRepository.save(movie);
            return "Movie with ID " + id + " updated!";
        }).orElse("Movie not found!");
    }

    // Delete a movie
    @DeleteMapping("/{id}")
    public String deleteMovie(@PathVariable int id) {
        movieRepository.deleteById(id);
        return "Movie with ID " + id + " deleted!";
    }

    // Seed some dummy data
    @GetMapping("/seed")
    public String seedMovies() {
        movieRepository.save(new Movie("Inception", "Christopher Nolan", 2010, "Sci-Fi"));
        movieRepository.save(new Movie("The Godfather", "Francis Ford Coppola", 1972, "Crime"));
        movieRepository.save(new Movie("Parasite", "Bong Joon-ho", 2019, "Thriller"));
        movieRepository.save(new Movie("The Dark Knight", "Christopher Nolan", 2008, "Action"));
        return "Sample movies added!";
    }
}
