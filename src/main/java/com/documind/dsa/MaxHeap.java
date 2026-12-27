
package com.documind.dsa;

public class MaxHeap {

    // Store page number and relevance score
    public static class HeapNode {

        private int pageNumber;
        private int score;

        public HeapNode(int pageNumber, int score) {
            this.pageNumber = pageNumber;
            this.score = score;
        }

        public int getPageNumber() {
            return pageNumber;
        }

        public int getScore() {
            return score;
        }
    }

    private HeapNode[] heap;
    private int size;
    private int capacity;

    public MaxHeap() {
        capacity = 10;
        size = 0;
        heap = new HeapNode[capacity];
    }

    // Increase array capacity when full
    private void resize() {

        capacity = capacity * 2;

        HeapNode[] newHeap = new HeapNode[capacity];

        for (int i = 0; i < size; i++) {
            newHeap[i] = heap[i];
        }

        heap = newHeap;
    }

    // Swap two nodes
    private void swap(int i, int j) {

        HeapNode temp = heap[i];

        heap[i] = heap[j];

        heap[j] = temp;
    }

    // Insert a new page and its score
    public void insert(int pageNumber, int score) {

        if (size == capacity) {
            resize();
        }

        HeapNode newNode = new HeapNode(pageNumber, score);

        heap[size] = newNode;

        int current = size;

        size++;

        // Move node upward if its score is greater
        while (current > 0) {

            int parent = (current - 1) / 2;

            if (heap[current].score > heap[parent].score) {

                swap(current, parent);

                current = parent;

            } else {
                break;
            }
        }
    }

    // Remove and return the highest-scoring page
    public HeapNode extractMax() {

        if (size == 0) {
            return null;
        }

        HeapNode maxNode = heap[0];

        heap[0] = heap[size - 1];

        heap[size - 1] = null;

        size--;

        heapify(0);

        return maxNode;
    }

    // Restore Max Heap property
    private void heapify(int index) {

        int largest = index;

        int left = 2 * index + 1;

        int right = 2 * index + 2;

        if (left < size &&
                heap[left].score > heap[largest].score) {

            largest = left;
        }

        if (right < size &&
                heap[right].score > heap[largest].score) {

            largest = right;
        }

        if (largest != index) {

            swap(index, largest);

            heapify(largest);
        }
    }

    // Check whether heap is empty
    public boolean isEmpty() {
        return size == 0;
    }

    // Return number of elements
    public int getSize() {
        return size;
    }
}
