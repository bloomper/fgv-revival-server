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

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ParticipantNameTest {

    @Test
    void theNicknamesGoInQuotesBetweenTheFirstAndTheLastName() {
        assertThat(ParticipantName.label("Anna", "Andersson", "Spexis")).isEqualTo("Anna ”Spexis” Andersson");
        assertThat(ParticipantName.label("Anna", "Andersson", "Spexis, anna, Ankan, spexis")).isEqualTo("Anna ”Spexis” ”Ankan” Andersson");
    }

    @Test
    void withoutANicknameTheNameAsItIs() {
        assertThat(ParticipantName.label("Bo", "Berg", null)).isEqualTo("Bo Berg");
        assertThat(ParticipantName.label("Okänd", "", " ")).isEqualTo("Okänd");
    }
}
