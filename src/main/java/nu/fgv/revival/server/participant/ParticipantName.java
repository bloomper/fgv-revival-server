/*
 * Copyright 2026 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package nu.fgv.revival.server.participant;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * A participant's name as Spexipedia shows a spexare's (and the web's {@code participantName}): the nicknames in
 * quotes between the first and the last name, "Anna ”Spexis” Andersson". The nickname field may hold several
 * nicknames, comma separated; each is quoted on its own, and one that only repeats a name is left out.
 *
 * @author Anders Jacobsson
 * @since 1.0
 */
public final class ParticipantName {

    private static final Locale SWEDISH = Locale.forLanguageTag("sv");

    private ParticipantName() {
    }

    public static String label(final @Nullable String firstName, final @Nullable String lastName, final @Nullable String nickName) {
        final String first = firstName == null ? "" : firstName.strip();
        final String last = lastName == null ? "" : lastName.strip();
        final List<String> names = new ArrayList<>(Arrays.asList((first + " " + last).strip().split("\\s+")));

        names.add(first);
        names.add(last);

        final List<String> parts = new ArrayList<>();

        if (!first.isEmpty()) {
            parts.add(first);
        }

        final List<String> nicknames = new ArrayList<>();

        for (final String part : (nickName == null ? "" : nickName).split(",")) {
            final String nick = part.strip();

            if (!nick.isEmpty() && names.stream().noneMatch(n -> same(n, nick)) && nicknames.stream().noneMatch(n -> same(n, nick))) {
                nicknames.add(nick);
                parts.add("”" + nick + "”");
            }
        }
        if (!last.isEmpty()) {
            parts.add(last);
        }
        return String.join(" ", parts);
    }

    private static boolean same(final String a, final String b) {
        return a.toLowerCase(SWEDISH).equals(b.toLowerCase(SWEDISH));
    }
}
