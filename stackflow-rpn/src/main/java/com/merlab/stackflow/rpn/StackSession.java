/*
 * Copyright 2026 Merly Abondano
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.merlab.stackflow.rpn;

import com.merlab.stackflow.domain.error.ConflictException;
import com.merlab.stackflow.domain.stack.StackElement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * One RPN stack that stays between calls (DISENO_REVISION_3 §5, step E2.2). It is limited in depth and in the number of
 * values, so no session can fill the memory of the server. Pure Java; one thread at a time, {@code RPNStackServiceBean}
 * takes care of that.
 */
public final class StackSession {

    private final String id;
    private final int maxDepth;
    private final int maxValues;
    private List<StackElement> elements = List.of();

    /**
     * An empty stack.
     *
     * @param maxDepth  most elements
     * @param maxValues most numbers in all elements together
     */
    public StackSession(String id, int maxDepth, int maxValues) {
        this.id = Objects.requireNonNull(id, "id");
        if (maxDepth < 1 || maxValues < 1) {
            throw new IllegalArgumentException("the limits must be positive");
        }
        this.maxDepth = maxDepth;
        this.maxValues = maxValues;
    }

    public String id() {
        return id;
    }

    public int maxDepth() {
        return maxDepth;
    }

    /** Number of elements. */
    public int depth() {
        return elements.size();
    }

    /**
     * Puts elements on the stack, the last one on top: all or none.
     *
     * @throws ConflictException if the stack would become too large
     */
    public void push(List<StackElement> more) {
        List<StackElement> all = new ArrayList<>(elements);
        all.addAll(more);
        replace(all);
    }

    /**
     * Takes the top element away.
     *
     * @throws ConflictException if the stack is empty
     */
    public StackElement pop() {
        if (elements.isEmpty()) {
            throw new ConflictException("The stack is empty");
        }
        StackElement top = peek();
        elements = List.copyOf(elements.subList(0, elements.size() - 1));
        return top;
    }

    /** The top element; {@code null} if the stack is empty. */
    public StackElement peek() {
        return elements.isEmpty() ? null : elements.get(elements.size() - 1);
    }

    /** The whole stack, bottom first; it does not change later. */
    public List<StackElement> snapshot() {
        return elements;
    }

    /**
     * Takes over the stack that an operation has left.
     *
     * @throws ConflictException if it is too large; the old one stays
     */
    public void replace(List<StackElement> stack) {
        if (stack.size() > maxDepth) {
            throw new ConflictException("The stack may hold at most " + maxDepth + " elements");
        }
        if (stack.stream().mapToLong(StackElement::size).sum() > maxValues) {
            throw new ConflictException("The stack may hold at most " + maxValues + " values");
        }
        elements = List.copyOf(stack);
    }
}
