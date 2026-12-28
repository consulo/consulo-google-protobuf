/*
 * Copyright 2013-2026 consulo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.intellij.protobuf.ide.style;

import com.intellij.protobuf.lang.PbFileType;
import com.intellij.protobuf.lang.PbLanguage;
import consulo.annotation.component.ExtensionImpl;
import consulo.language.Language;
import consulo.language.codeStyle.property.CodeStyleDescription;
import consulo.language.codeStyle.property.CodeStylePage;
import consulo.language.codeStyle.property.LanguageCodeStyleProvider;
import consulo.language.codeStyle.property.StandardCodeStyle;
import consulo.language.codeStyle.property.StandardCodeStylePages;
import consulo.language.codeStyle.property.StandardIndents;
import google.protobuf.localize.ProtobufIdeLocalize;

@ExtensionImpl
public class PbCodeStyleProvider implements LanguageCodeStyleProvider {
    @Override
    public Language getLanguage() {
        return PbLanguage.INSTANCE;
    }

    @Override
    public void describe(CodeStyleDescription description) {
        description.defaults()
            .set(StandardCodeStyle.TAB_SIZE, 2)
            .set(StandardCodeStyle.INDENT_SIZE, 2)
            .set(StandardCodeStyle.CONTINUATION_INDENT_SIZE, 4);

        description.indents(StandardIndents.SMART);

        description.page(StandardCodeStylePages.SPACES)
            .add(
                StandardCodeStyle.SPACE_AROUND_ASSIGNMENT_OPERATORS,
                StandardCodeStyle.SPACE_WITHIN_BRACES,
                StandardCodeStyle.SPACE_WITHIN_BRACKETS,
                StandardCodeStyle.SPACE_WITHIN_PARENTHESES,
                StandardCodeStyle.SPACE_BEFORE_COMMA,
                StandardCodeStyle.SPACE_AFTER_COMMA
            );

        description.page(StandardCodeStylePages.BLANK_LINES)
            .add(StandardCodeStyle.KEEP_BLANK_LINES_IN_CODE);

        description.page(StandardCodeStylePages.WRAPPING)
            .add(StandardCodeStyle.RIGHT_MARGIN, StandardCodeStyle.KEEP_LINE_BREAKS);

        for (CodeStylePage page : description.getPages()) {
            page.sample(ProtobufIdeLocalize.codestyleProto(), PbFileType.INSTANCE);
        }
    }
}
