package gg.mylittleplanet.commons.mongo.single;

import dev.morphia.Datastore;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

import static gg.mylittleplanet.commons.MLPCommons.INSTANCE;

/**
 * A Morphia-backed implementation for a single value.
 */
@RequiredArgsConstructor
@Getter
// FIXME improve this class. Make it more modular, more and better methods.
//  Something closer to other mongo data managers, just focused on single value modifications and handling.
//  Also by default the methods should not run async..
public abstract class MongoSingleDataManager<T extends MongoSingleData> {
    private final @NotNull Logger logger = INSTANCE.getLogger();
    private final @NotNull Datastore datastore;
    private final @NotNull Class<T> entityClass;
    private @Nullable T data;

    /**
     * Sets the entity to the manager and saves it asynchronously.
     *
     * @param dataToSet The entity to set
     */
    public void setAsync(@Nullable T dataToSet) {
        final boolean changed = !Objects.equals(dataToSet, this.data);
        if (changed) {
            INSTANCE.getAsyncRunner().runAsync(() -> {
                if (dataToSet != null)
                    this.datastore.save(dataToSet);
                else if (this.data != null)
                    this.datastore.delete(this.data);
            });
        }

        this.data = dataToSet;
    }

    /**
     * Create a value if it doesn't exist in the database.
     * @param dataToCreate Data to create
     * @return CompletableFuture with the success boolean
     */
    public @NotNull CompletableFuture<@NotNull Boolean> createIfNotExists(@NotNull T dataToCreate) {
        return CompletableFuture.supplyAsync(() -> {
            if (this.datastore.find(this.entityClass).first() != null)
                return false;

            this.datastore.save(dataToCreate);
            this.data = dataToCreate;
            return true;
        });
    }

    /**
     * Attempts to delete the data from database.
     * @return CompletableFuture with the success boolean
     */
    public @NotNull CompletableFuture<@NotNull Boolean> delete() {
        this.data = null;
        return CompletableFuture.supplyAsync(() ->
                this.datastore.find(this.entityClass).findAndDelete() != null
        );
    }

    /**
     * Loads the entity from MongoDB.
     *
     * @return true if the load operation was successful
     */
    public boolean loadAction() {
        final T data = this.datastore.find(this.entityClass).first();
        if (data == null) return false; // data not found

        this.data = data;
        return true;
    }
}