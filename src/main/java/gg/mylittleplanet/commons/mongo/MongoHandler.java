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
        final CodecRegistry registry = MongoClientSettings.getDefaultCodecRegistry();

        // needs to be after custom registries, otherwise it will try first the pojo codec instead of the custom one
        final CodecRegistry pojoCodecRegistry = CodecRegistries.fromProviders(
                PojoCodecProvider.builder()
                        .conventions(Conventions.DEFAULT_CONVENTIONS)
                        .automatic(true)
                        .build()
        );

        if (customRegistryFunction != null) {
            final CodecRegistry customRegistry = customRegistryFunction.apply(registry);
            return CodecRegistries.fromRegistries(
                    customRegistry,
                    registry,
                    pojoCodecRegistry
            );
        } else {
            return CodecRegistries.fromRegistries(
                    registry,
                    pojoCodecRegistry
            );
        }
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
            @NotNull ClassLoader classLoader,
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

        final MongoClientSettings clientSettings = MongoClientSettings.builder()
                .applyConnectionString(connectionString)
                .uuidRepresentation(UuidRepresentation.STANDARD)
                .codecRegistry(customCodecRegistry)
                .build();

        final MongoClient mongoClient = MongoClients.create(clientSettings);

        final MorphiaConfig config = ManualMorphiaConfig.configure()
                .packages(packages)
                .uuidRepresentation(UuidRepresentation.STANDARD)
                .discriminatorKey("") // Removes discriminator keys
                .storeEmpties(true)
                .storeNulls(true)
                .database(databaseName)
                .applyIndexes(true)
                .classLoader(classLoader);

        return Morphia.createDatastore(mongoClient, config);
    }
}
