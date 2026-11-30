import java.util.ArrayList;
import java.util.List;

public class RunwayBST {
    public static class Node {
        public long start;
        public long end;
        public String id;
        public Flight flight;
        public Node left;
        public Node right;

        public Node(Flight f) {
            start = f.start;
            end = f.end;
            id = f.id;
            flight = f;
        }
    }

    private final String name;
    private Node root;
    private int size = 0;
    private boolean removed;
    public boolean trace = false;

    public RunwayBST(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public int size() {
        return size;
    }

    private int compare(long s, String id, Node x) {
        return Flight.compareKeys(s, id, x.start, x.id);
    }

    public void insert(Flight f) {
        Node node = new Node(f);
        size++;
        if (root == null) {
            root = node;
            return;
        }
        Node x = root;
        while (true) {
            if (compare(node.start, node.id, x) < 0) {
                if (x.left == null) {
                    x.left = node;
                    return;
                }
                x = x.left;
            } else {
                if (x.right == null) {
                    x.right = node;
                    return;
                }
                x = x.right;
            }
        }
    }

    public Node search(long s, String id) {
        Node x = root;
        String path = "";
        while (x != null && compare(s, id, x) != 0) {
            path += x.id + " -> ";
            if (compare(s, id, x) < 0) {
                x = x.left;
            } else {
                x = x.right;
            }
        }
        if (trace) {
            System.out.println("  BST path: " + path + (x == null ? "NIL" : x.id));
        }
        return x;
    }

    public boolean delete(long s, String id) {
        removed = false;
        root = delete(root, s, id);
        if (removed) {
            size--;
        }
        return removed;
    }

    private Node delete(Node x, long s, String id) {
        if (x == null) {
            return null;
        }
        int c = compare(s, id, x);
        if (c < 0) {
            x.left = delete(x.left, s, id);
            return x;
        }
        if (c > 0) {
            x.right = delete(x.right, s, id);
            return x;
        }
        removed = true;
        if (x.left == null) {
            return x.right;
        }
        if (x.right == null) {
            return x.left;
        }
        Node succ = x.right;
        while (succ.left != null) {
            succ = succ.left;
        }
        x.start = succ.start;
        x.end = succ.end;
        x.id = succ.id;
        x.flight = succ.flight;
        x.right = delete(x.right, succ.start, succ.id);
        return x;
    }

    public List<Flight> inorder() {
        List<Flight> list = new ArrayList<>();
        inorder(root, list);
        return list;
    }

    private void inorder(Node x, List<Flight> list) {
        if (x == null) {
            return;
        }
        inorder(x.left, list);
        list.add(x.flight);
        inorder(x.right, list);
    }

    public Node predecessor(long s, String id) {
        Node x = root;
        Node best = null;
        while (x != null) {
            if (compare(s, id, x) > 0) {
                best = x;
                x = x.right;
            } else {
                x = x.left;
            }
        }
        return best;
    }

    public Node successor(long s, String id) {
        Node x = root;
        Node best = null;
        while (x != null) {
            if (compare(s, id, x) < 0) {
                best = x;
                x = x.left;
            } else {
                x = x.right;
            }
        }
        return best;
    }

    public List<Flight> conflicts(long start, long end, String id) {
        List<Flight> list = new ArrayList<>();
        Node pred = predecessor(start, id);
        if (pred != null && pred.end > start) {
            list.add(pred.flight);
        }
        Node next = successor(start, id);
        if (trace) {
            System.out.println("  neighbours: pred=" + (pred == null ? "NIL" : pred.id)
                    + "  succ=" + (next == null ? "NIL" : next.id));
        }
        while (next != null && next.start < end) {
            list.add(next.flight);
            next = successor(next.start, next.id);
        }
        return list;
    }

    public List<Flight> rangeSearch(long low, long high) {
        List<Flight> list = new ArrayList<>();
        rangeSearch(root, low, high, list);
        return list;
    }

    private void rangeSearch(Node x, long low, long high, List<Flight> list) {
        if (x == null) {
            return;
        }
        if (x.start >= low) {
            rangeSearch(x.left, low, high, list);
        }
        if (x.start >= low && x.start < high) {
            list.add(x.flight);
        }
        if (x.start < high) {
            rangeSearch(x.right, low, high, list);
        }
    }

    public int height() {
        return height(root);
    }

    private int height(Node x) {
        if (x == null) {
            return -1;
        }
        return 1 + Math.max(height(x.left), height(x.right));
    }
}
