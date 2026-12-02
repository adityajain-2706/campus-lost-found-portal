package com.example.lostfound.service;

import com.example.lostfound.model.Item;
import com.example.lostfound.model.ItemStatus;
import com.example.lostfound.model.ItemType;
import com.example.lostfound.repository.ItemRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class ItemService {

    private final ItemRepository repo;

    public ItemService(ItemRepository repo) {
        this.repo = repo;
    }

    public Item create(Item item) {
        // The client cannot choose the id or create an already-claimed item
        item.setId(null);
        item.setStatus(ItemStatus.OPEN);
        return repo.save(item);
    }

    public List<Item> search(String keyword, ItemType type, ItemStatus status) {
        List<Item> items = (keyword == null || keyword.isBlank())
                ? repo.findAll()
                : repo.findByTitleContainingIgnoreCaseOrDescriptionContainingIgnoreCase(keyword, keyword);

        // Filtering by type and status is done in memory; for a very large
        // table this would be moved into the database query
        return items.stream()
                .filter(i -> type == null || i.getType() == type)
                .filter(i -> status == null || i.getStatus() == status)
                .collect(Collectors.toList());
    }

    public Item getById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Item not found with id " + id));
    }

    public Item update(Long id, Item updated) {
        Item item = getById(id);
        item.setTitle(updated.getTitle());
        item.setCategory(updated.getCategory());
        item.setType(updated.getType());
        item.setContact(updated.getContact());
        item.setDescription(updated.getDescription());
        item.setLocation(updated.getLocation());
        item.setDate(updated.getDate());
        return repo.save(item);
    }

    public Item claim(Long id) {
        Item item = getById(id);
        if (item.getStatus() == ItemStatus.CLAIMED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Item already claimed");
        }
        item.setStatus(ItemStatus.CLAIMED);
        return repo.save(item);
    }

    public List<Item> findMatches(Long id) {
        Item item = getById(id);
        ItemType opposite = (item.getType() == ItemType.LOST)
                ? ItemType.FOUND
                : ItemType.LOST;
        return repo.findByTypeAndCategoryIgnoreCaseAndStatus(
                opposite, item.getCategory(), ItemStatus.OPEN);
    }

    public void delete(Long id) {
        Item item = getById(id);
        repo.delete(item);
    }
}
