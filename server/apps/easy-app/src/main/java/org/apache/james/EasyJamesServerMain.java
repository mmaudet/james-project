/****************************************************************
 * Licensed to the Apache Software Foundation (ASF) under one   *
 * or more contributor license agreements.  See the NOTICE file *
 * distributed with this work for additional information        *
 * regarding copyright ownership.  The ASF licenses this file   *
 * to you under the Apache License, Version 2.0 (the            *
 * "License"); you may not use this file except in compliance   *
 * with the License.  You may obtain a copy of the License at   *
 *                                                              *
 *   http://www.apache.org/licenses/LICENSE-2.0                 *
 *                                                              *
 * Unless required by applicable law or agreed to in writing,   *
 * software distributed under the License is distributed on an  *
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY       *
 * KIND, either express or implied.  See the License for the    *
 * specific language governing permissions and limitations      *
 * under the License.                                           *
 ****************************************************************/

package org.apache.james;

import org.apache.james.data.UsersRepositoryModuleChooser;
import org.apache.james.mailbox.extractor.TextExtractor;
import org.apache.james.mailbox.store.extractor.JsoupTextExtractor;
import org.apache.james.modules.MailboxModule;
import org.apache.james.modules.MailetProcessingModule;
import org.apache.james.modules.RunArgumentsModule;
import org.apache.james.modules.data.JPADataModule;
import org.apache.james.modules.data.JPAUsersRepositoryModule;
import org.apache.james.modules.data.SieveJPARepositoryModules;
import org.apache.james.modules.mailbox.DefaultEventModule;
import org.apache.james.modules.mailbox.JPAMailboxModule;
import org.apache.james.modules.mailbox.LuceneSearchMailboxModule;
import org.apache.james.modules.mailbox.MemoryDeadLetterModule;
import org.apache.james.modules.mailbox.ReIndexingTaskSerializationModule;
import org.apache.james.modules.protocols.AcmeServerModule;
import org.apache.james.modules.protocols.IMAPServerModule;
import org.apache.james.modules.protocols.ManageSieveServerModule;
import org.apache.james.modules.protocols.POP3ServerModule;
import org.apache.james.modules.protocols.ProtocolHandlerModule;
import org.apache.james.modules.protocols.SMTPServerModule;
import org.apache.james.modules.queue.activemq.ActiveMQQueueModule;
import org.apache.james.modules.server.AcmeRoutesModule;
import org.apache.james.modules.server.AdminUIModule;
import org.apache.james.modules.server.DataRoutesModules;
import org.apache.james.modules.server.DefaultProcessorsConfigurationProviderModule;
import org.apache.james.modules.server.InconsistencyQuotasSolvingRoutesModule;
import org.apache.james.modules.server.JMXServerModule;
import org.apache.james.modules.server.MailQueueRoutesModule;
import org.apache.james.modules.server.MailRepositoriesRoutesModule;
import org.apache.james.modules.server.MailboxRoutesModule;
import org.apache.james.modules.server.NoJwtModule;
import org.apache.james.modules.server.OAuthRoutesModule;
import org.apache.james.modules.server.RawPostDequeueDecoratorModule;
import org.apache.james.modules.server.ReIndexingModule;
import org.apache.james.modules.server.SieveRoutesModule;
import org.apache.james.modules.server.TaskManagerModule;
import org.apache.james.modules.server.WebAdminMailOverWebModule;
import org.apache.james.modules.server.WebAdminReIndexingTaskSerializationModule;
import org.apache.james.modules.server.WebAdminServerModule;

import com.google.inject.Module;
import com.google.inject.util.Modules;

/**
 * Main entry point for James Easy Deploy Server.
 * <p>
 * This server bundles:
 * <ul>
 *   <li>JPA-based storage (H2 embedded or PostgreSQL)</li>
 *   <li>ACME/Let's Encrypt certificate management</li>
 *   <li>OAuth2/OIDC integration for WebAdmin</li>
 *   <li>WebAdmin UI for browser-based administration</li>
 *   <li>Full IMAP, SMTP, POP3 protocol support</li>
 * </ul>
 * </p>
 */
public class EasyJamesServerMain implements JamesServerMain {

    /**
     * WebAdmin module with all routes including ACME, OAuth, and UI.
     */
    private static final Module WEBADMIN = Modules.combine(
        new WebAdminServerModule(),
        new DataRoutesModules(),
        new InconsistencyQuotasSolvingRoutesModule(),
        new MailboxRoutesModule(),
        new MailQueueRoutesModule(),
        new MailRepositoriesRoutesModule(),
        new ReIndexingModule(),
        new SieveRoutesModule(),
        new WebAdminReIndexingTaskSerializationModule(),
        new WebAdminMailOverWebModule(),
        // ACME Routes (Sprint 2)
        new AcmeRoutesModule(),
        // OAuth Routes (Sprint 3)
        new OAuthRoutesModule(),
        // WebAdmin UI (Sprint 4-5)
        new AdminUIModule());

    /**
     * Protocol servers module.
     */
    private static final Module PROTOCOLS = Modules.combine(
        new IMAPServerModule(),
        new ManageSieveServerModule(),
        new POP3ServerModule(),
        new ProtocolHandlerModule(),
        new SMTPServerModule(),
        WEBADMIN);

    /**
     * Search module using Lucene.
     */
    private static final Module SEARCH_MODULE = Modules.combine(
        new LuceneSearchMailboxModule(),
        binder -> binder.bind(TextExtractor.class).toInstance(new JsoupTextExtractor()));

    /**
     * Core JPA server module combining storage, queue, and events.
     */
    private static final Module JPA_SERVER_MODULE = Modules.combine(
        SEARCH_MODULE,
        new ActiveMQQueueModule(),
        new NaiveDelegationStoreModule(),
        new DefaultProcessorsConfigurationProviderModule(),
        new JPADataModule(),
        new JPAMailboxModule(),
        new MailboxModule(),
        new ReIndexingTaskSerializationModule(),
        new NoJwtModule(),
        new RawPostDequeueDecoratorModule(),
        new SieveJPARepositoryModules(),
        new DefaultEventModule(),
        new TaskManagerModule(),
        new MemoryDeadLetterModule());

    /**
     * Easy server module adding ACME support.
     */
    private static final Module EASY_SERVER_MODULE = Modules.combine(
        JPA_SERVER_MODULE,
        // ACME Server (Sprint 1-2)
        new AcmeServerModule());

    /**
     * Aggregate module combining all Easy Deploy features.
     */
    private static final Module EASY_MODULE_AGGREGATE = Modules.combine(
        new MailetProcessingModule(),
        EASY_SERVER_MODULE,
        PROTOCOLS);

    public static void main(String[] args) throws Exception {
        ExtraProperties.initialize();

        EasyJamesConfiguration configuration = EasyJamesConfiguration.builder()
            .useWorkingDirectoryEnvProperty()
            .build();

        LOGGER.info("Loading configuration {}", configuration.toString());
        GuiceJamesServer server = createServer(configuration)
            .combineWith(new JMXServerModule())
            .overrideWith(new RunArgumentsModule(args));

        JamesServerMain.main(server);
    }

    static GuiceJamesServer createServer(EasyJamesConfiguration configuration) {
        return GuiceJamesServer.forConfiguration(configuration)
            .combineWith(EASY_MODULE_AGGREGATE)
            .combineWith(new UsersRepositoryModuleChooser(new JPAUsersRepositoryModule())
                .chooseModules(configuration.getUsersRepositoryImplementation()));
    }
}
