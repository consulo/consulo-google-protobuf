/*
 * Copyright 2019 Google LLC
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
package com.intellij.protobuf.lang.resolve;

import com.intellij.protobuf.lang.psi.*;
import com.intellij.protobuf.lang.psi.util.PbPsiUtil;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.function.Predicate;

import static com.intellij.protobuf.lang.psi.util.PbPsiUtil.*;

/**
 * Predicates to restrict resolve results.
 */
public class ResolveFilters {
    // Static instances for filters that require no parametrization.

    private static final Predicate<PbSymbol> anySymbol = (element) -> true;

    private static final Predicate<PbSymbol> packageOrMessage =
        (element) -> isPackageElement(element) || isMessageElement(element);

    private static final Predicate<PbSymbol> packageOrMessageWithExtension =
        (element) -> isPackageElement(element)
            || isMessageElement(element) && messageHasExtension((PbMessageType) element);

    private static final Predicate<PbSymbol> packageOrType =
        (element) -> isPackageElement(element) || isTypeElement(element);

    private static final Predicate<PbSymbol> symbolOwner = PbSymbolOwner.class::isInstance;

    private static final Predicate<PbSymbol> unsuggestableFilter = PbPsiUtil::isGeneratedMapEntry;

    private static boolean messageHasExtension(PbMessageType message) {
        return message
            .getStatements()
            .stream()
            .anyMatch(
                statement -> PbPsiUtil.isExtendElement(statement)
                    || (statement instanceof PbMessageType messageType && messageHasExtension(messageType))
            );
    }

    /**
     * Matches any PbSymbol.
     */
    @NotNull
    public static Predicate<PbSymbol> anySymbol() {
        return anySymbol;
    }

    /**
     * Matches any PbPackageName or PbMessageType.
     */
    @NotNull
    public static Predicate<PbSymbol> packageOrMessage() {
        return packageOrMessage;
    }

    /**
     * Matches any PbPackageName or a PbMessageType that contains an extension.
     */
    @NotNull
    public static Predicate<PbSymbol> packageOrMessageWithExtension() {
        return packageOrMessageWithExtension;
    }

    /**
     * Matches any PbPackageName or PbNamedTypeElement.
     */
    @NotNull
    public static Predicate<PbSymbol> packageOrType() {
        return packageOrType;
    }

    /**
     * Matches any PbSymbolOwner.
     */
    @NotNull
    public static Predicate<PbSymbol> symbolOwner() {
        return symbolOwner;
    }

    /**
     * Matches fields that extend the given type.
     */
    @NotNull
    public static Predicate<PbSymbol> extendedFromType(PbNamedTypeElement typeElement) {
        return (element) -> element instanceof PbField field && PbPsiUtil.fieldIsExtension(field, typeElement);
    }

    /**
     * Matches fields of the given type, or fields that extend it.
     */
    @NotNull
    public static Predicate<PbSymbol> extendedFromTypeOrMember(PbNamedTypeElement typeElement) {
        return element -> element instanceof PbField field && PbPsiUtil.fieldIsExtensionOrMember(field, typeElement);
    }

    /**
     * Returns the base filter with additional filtering of unsuggestable items.
     */
    @Nullable
    public static Predicate<PbSymbol> withUnsuggestableFilter(@Nullable Predicate<PbSymbol> base) {
        if (base == null) {
            return null;
        }
        return base.and(unsuggestableFilter().negate());
    }

    /**
     * Returns a predicate that matches elements that should NOT be suggested.
     */
    private static Predicate<PbSymbol> unsuggestableFilter() {
        return unsuggestableFilter;
    }

    private ResolveFilters() {
    }
}
