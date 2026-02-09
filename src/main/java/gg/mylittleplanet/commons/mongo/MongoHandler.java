package gg.mylittleplanet.commons.mongo;

import com.mongodb.ConnectionString;
import com.mongodb.Function;
import com.mongodb.MongoClientSettings;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import dev.morphia.Datastore;
import dev.morphia.Morphia;
import dev.morphia.config.ManualMorphiaConfig;
import dev.morphia.config.MorphiaConfig;
import lombok.experimental.UtilityClass;
import org.bson.UuidRepresentation;
import org.bson.codecs.configuration.CodecRegistries;
import org.bson.codecs.configuration.CodecRegistry;
import org.bson.codecs.pojo.Conventions;
import org.bson.codecs.pojo.PojoCodecProvider;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Utility class for handling MongoDB connections and Morphia datastore initialization.
 * Provides methods to create a MongoDB client and configure Morphia with custom codecs.
 */
@UtilityClass
public class MongoHandler {

    public static @NotNull CodecRegistry getCodecRegistry(
            @Nullable Function<@NotNull CodecRegistry, @NotNull CodecRegistry> customRegistryFunction
    ) {
        final CodecRegistry registry = CodecRegistries.fromProviders(
                MongoClientSettings.getDefaultCodecRegistry()
        );

        // needs to be after custom registries, otherwise it will try first the pojo codec instead of the custom one
        final CodecRegistry pojoCodecRegistry = CodecRegistries.fromProviders(
                PojoCodecProvider.builder()
                        .conventions(Conventions.DEFAULT_CONVENTIONS)
                        .automatic(true)
                        .build()
        );

        final CodecRegistry finalRegistry = CodecRegistries.fromRegistries(
                registry, pojoCodecRegistry
        );

        if (customRegistryFunction != null) {
            return CodecRegistries.fromRegistries(
                    customRegistryFunction.apply(finalRegistry),
                    finalRegistry
            );
        }

        return finalRegistry;
    }

    public static @NotNull Datastore initMongoDBAndMorphia(
            @Nullable String uri,
            @NotNull String host,
            int port,
            @NotNull String username,
            @NotNull String password,
            @NotNull String authDb,
            @NotNull String databaseName,
            @NotNull List<String> packages,
            @NotNull CodecRegistry customCodecRegistry
    ) {
        ConnectionString connectionString;
        if (uri != null && !uri.isEmpty()) {
            // Use URI to connect
            connectionString = new ConnectionString(uri);
        } else {
            // Use individual properties to connect
            final String connectionStr = String.format(
                    "mongodb://%s:%s@%s:%d/?authSource=%s",
                    username, password, host, port, authDb
            );

            connectionString = new ConnectionString(connectionStr);
        }

        final MorphiaConfig config = ManualMorphiaConfig.configure()
                .applyIndexes(true)
                .packages(packages)
                .autoImportModels(true)
                .uuidRepresentation(UuidRepresentation.STANDARD)
                .codecProvider(customCodecRegistry)
                .discriminatorKey("") // Removes discriminator keys
                .storeEmpties(true)
                .storeNulls(true)
                .database(databaseName);


        // Create MongoDB client
        final MongoClient mongoClient = MongoClients.create(
                MongoClientSettings.builder()
                        .applyConnectionString(connectionString)
                        .uuidRepresentation(UuidRepresentation.STANDARD)
                        .codecRegistry(customCodecRegistry)
                        .build()
        );

        return Morphia.createDatastore(mongoClient, config);

    }
}
