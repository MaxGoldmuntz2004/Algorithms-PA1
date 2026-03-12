/**
 * This class represents a text based Map application.
 * It provides a way to find the shortest/fastest path between two locations on Brandeis campus
 */
package main;

import java.io.File;
import java.io.PrintWriter;
import java.io.FileNotFoundException;
import java.util.Arrays;
import java.util.Scanner;

import datastructures.HashTable;
import datastructures.MinHeap;

public class Map {
    private final static String vertexPath = "MapDataVertices.txt";
    private final static String edgePath = "MapDataEdges.txt";
    Graph graph;
    public static void main(String[] args) throws FileNotFoundException {
        new Map().run();
    }

    /**
     * Initializes an instance of Map with a graph representation of all campus locations and paths
     */
    public Map() throws FileNotFoundException {
        Vertex[] vertices = getVertexData();
        Edge[] edges = getEdgeData();
        this.graph = new Graph(vertices, edges);
    }

    /**
     * Runs the Map application using input from the console
     */
    private void run() throws FileNotFoundException {
        Vertex[] vertices = graph.getVertices();
        ConsoleIO console = new ConsoleIO(mapVertexLabelToIndex(vertices));
        int start = console.getStartVertex();
        int destination;
        boolean optimizingTime, usePrims;
        while (start != -1) {
            destination = console.getDestinationVertex(start);
            optimizingTime = console.getPriorityMetric();
            if (destination == -1) {
                usePrims = console.getPrims();
                Graph minimumSpanningTree = minimumSpanningTree(usePrims, optimizingTime);
                Edge[] tour = preorderTraversal(minimumSpanningTree, start);
                Edge[] tempTour = replaceSuccessiveEdges(tour, optimizingTime);
                while (totalPriority(tempTour, optimizingTime) < totalPriority(tour, optimizingTime)) {
                    tour = tempTour;
                    tempTour = replaceSuccessiveEdges(tour, optimizingTime);
                }
                console.outputTour(tour, minimumSpanningTree, vertices);
                writeOutput(tour);
            } else {
                Edge[] path = dijkstra(start, destination, optimizingTime);
                console.outputPath(path, vertices);
                writeOutput(path);
            }
            start = console.getStartVertex();
        }
    }

    /**
     * @return Vertex array that holds every map location (including map corners and test vertex)
     * @throws FileNotFoundException if there is no file associated with the vertexPath variable
     */
    private Vertex[] getVertexData() throws FileNotFoundException {
        Vertex[] result = new Vertex[10];
        Scanner reader = new Scanner(new File(vertexPath));
        int index = 0;
        String temp;
        while (reader.hasNextLine()) {
            temp = reader.nextLine();
            if (temp.startsWith(String.valueOf(index))) {
                String[] arguments = temp.split(" ", 5);
                int id = Integer.parseInt(arguments[0]);
                String label = arguments[1];
                int x = Integer.parseInt(arguments[2]);
                int y = Integer.parseInt(arguments[3]);
                int nameSize = arguments[4].length();
                String name = arguments[4].substring(1, nameSize-1);

                result[index++] = new Vertex(id, label, x, y, name);
                if (index >= result.length) {
                    Vertex[] tempVertices = result;
                    result = new Vertex[index * 2];
                    for (int i = 0; i < index; i++) {
                        result[i] = tempVertices[i];
                    }
                }
            }
        }
        reader.close();
        if (index == result.length) return result;
        Vertex[] tempVertices = result;
        result = new Vertex[index];
        for (int i = 0; i < index; i++) {
            result[i] = tempVertices[i];
        }
        return result;
    }

    /**
     * @return Edge array that holds every path between two map locations (including map boundaries)
     * @throws FileNotFoundException if there is no file associated with the edgePath variable
     */
    private Edge[] getEdgeData() throws FileNotFoundException {
        Edge[] edges = new Edge[10];
        Scanner reader = new Scanner(new File(edgePath));
        int index = 0;
        String temp;
        while (reader.hasNextLine()) {
            temp = reader.nextLine();
            if (temp.startsWith(String.valueOf(index))) {
                String[] arguments = temp.split(" ", 10);
                int id  = Integer.parseInt(arguments[0]);
                String startVertexLabel = arguments[1];
                String destVertexLabel = arguments[2];
                int startVertexIndex = Integer.parseInt(arguments[3]);
                int destVertexIndex = Integer.parseInt(arguments[4]);
                int length = Integer.parseInt(arguments[5]);
                int angle = Integer.parseInt(arguments[6]);
                String direction = arguments[7];
                String code = arguments[8].substring(1, 2);
                int nameSize = arguments[9].length();
                String name = arguments[9].substring(1, nameSize-1);
                edges[index++] = new Edge(id, startVertexLabel, destVertexLabel, startVertexIndex, destVertexIndex, length, angle, direction, code, name);
                if (index >= edges.length) {
                    Edge[] tempEdges = edges;
                    edges = new Edge[index * 2];
                    for (int i = 0; i < index; i++) {
                        edges[i] = tempEdges[i];
                    }
                }
            }
        }
        reader.close();
        return edges;
    }

    /**
     * @param vertices a Vertex array of every possible map location
     * @return a HashTable that maps vertex labels to their associated id
     */
    private HashTable<String, Integer> mapVertexLabelToIndex(Vertex[] vertices) {
        HashTable<String, Integer> result = new HashTable<String, Integer>();
        for (Vertex v : vertices) {
            result.put(v.getLabel(), v.getId());
        }
        return result;
    }

    /**
     * @param route an Edge array representing a route on the campus
     * @param optimizingTime whether to use time or distance
     * @return the total time/distance of the route
     */
    private double totalPriority(Edge[] route, boolean optimizingTime) {
        double totalPriority = 0;
        for (Edge edge : route) {
            if (edge != null) totalPriority += edge.priority(optimizingTime);
        }
        return totalPriority;
    }

    /**
     * @param route a path/tour of the brandeis campus
     * Writes output to Route.txt, RouteCropped.txt, and RouteEdges.txt
     * @throws FileNotFoundException if any of the three output files do not support a PrintWriter
     */
    public void writeOutput(Edge[] route) throws FileNotFoundException {
        Vertex[] vertices = graph.getVertices();
        int MapWidthFeet = 5521;
        int MapHeightFeet = 4369;
        int MapWidthPixels = 2528;
        int MapHeightPixels = 2000;
        int CropLeft = 150;
        int CropDown = 125;
        PrintWriter routeWriter = new PrintWriter("Route.txt");
        PrintWriter routeCroppedWriter = new PrintWriter("RouteCropped.txt");
        PrintWriter routeEdgesWriter = new PrintWriter("RouteEdges.txt");
        for (Edge edge : route) {
            int a = vertices[edge.getStart()].getX() * MapHeightPixels / MapHeightFeet;
            int b = vertices[edge.getStart()].getY() * MapWidthPixels / MapWidthFeet;
            int c = vertices[edge.getDest()].getX() * MapHeightPixels / MapHeightFeet;
            int d = vertices[edge.getDest()].getY() * MapWidthPixels / MapWidthFeet;
            routeWriter.printf("%d %d %d %d%n", a, b, c, d);
            a -= CropLeft;
            b -= CropDown;
            c -= CropLeft;
            d -= CropDown;
            routeCroppedWriter.printf("%d %d %d %d%n", a, b, c, d);
            routeEdgesWriter.println(edge);
        }
        routeWriter.close();
        routeCroppedWriter.close();
        routeEdgesWriter.close();
    }

    /**
     * @param usePrims whether to use Prims or Kruskals MST algorithm
     * @param optimizingTime whether the MST is minimal with respect to time or distance
     * @return
     */
    public Graph minimumSpanningTree(boolean usePrims, boolean optimizingTime) {
        if (usePrims) {
            return minimumSpanningTreePrims(optimizingTime);
        }
        return minimumSpanningTreeKruskals(optimizingTime);
    }

    /**
     * @param optimizingTime whether the MST is minimal with respect to time or distance
     * @return a Graph representing an undirected MST of the campus graph (excluding map corners and test vertex)
     */
    private Graph minimumSpanningTreeKruskals(boolean optimizingTime) {
        Vertex[] vertices = graph.getVertices();
        Edge[] allEdges = graph.getAllEdges();
        int n = vertices.length;


        boolean[] include = new boolean[n];
        int includedCount = 0;
        for (int i = 0; i < n; i++) {
            if (vertices[i] != null && vertices[i].getId() >= 5) {
                include[i] = true;
                vertices[i].makeSet();
                includedCount++;
            } else {
                include[i] = false;
            }
        }

        // filter edges whose  endpoints are both included
        Edge[] filtered = new Edge[allEdges.length];
        int fCount = 0;
        for (Edge e : allEdges) {
            if (e == null) continue;
            int u = e.getStart();
            int v = e.getDest();
            if (u < 0 || v < 0 || u >= n || v >= n) continue;
            if (!include[u] || !include[v]) continue;
            filtered[fCount++] = e;
        }

        // merge symmetric pairs
        Edge[] merged = new Edge[fCount];
        double[] weights = new double[fCount];
        int mCount = 0;
        for (int i = 0; i < fCount; i++) {
            Edge e = filtered[i];
            if (e == null) continue;
            int u = e.getStart();
            int v = e.getDest();
            if (u > v) continue;
            Edge opp = graph.getOppositeEdge(e);
            if (opp == null) continue;
            merged[mCount] = e;
            weights[mCount] = (e.priority(optimizingTime) + opp.priority(optimizingTime)) / 2.0;
            mCount++;
        }

        // sort edges by weight
        for (int i = 0; i < mCount - 1; i++) {
            int min = i;
            for (int j = i + 1; j < mCount; j++) {
                if (weights[j] < weights[min]) min = j;
            }
            if (min != i) {
                Edge tmpE = merged[i]; merged[i] = merged[min]; merged[min] = tmpE;
                double tmpW = weights[i]; weights[i] = weights[min]; weights[min] = tmpW;
            }
        }

        // build MST
        Edge[] mstEdges = new Edge[includedCount - 1];
        int mstCount = 0;
        for (int i = 0; i < mCount && mstCount < includedCount - 1; i++) {
            Edge e = merged[i];
            int u = e.getStart();
            int v = e.getDest();
            Vertex ru = vertices[u].findSet();
            Vertex rv = vertices[v].findSet();
            if (ru != rv) {
                vertices[u].union(vertices[v]);
                mstEdges[mstCount++] = e;
            }
        }

        // construct graph
        Graph mst = new Graph(vertices);
        for (int i = 0; i < mstCount; i++) {
            Edge e = mstEdges[i];
            mst.addEdge(e);
            Edge back = graph.getOppositeEdge(e);
            if (back != null) mst.addEdge(back);
        }

        return mst;
    }

    /**
     * @param optimizingTime whether the MST is minimal with respect to time or distance
     * @return a Graph representing an undirected MST of the campus graph (excluding map corners and test vertex)
     */
    private Graph minimumSpanningTreePrims(boolean optimizingTime) {
        Vertex[] vertices = graph.getVertices();
        int n = vertices.length;

        // Only include real campus vertices (id >= 5)
        boolean[] include = new boolean[n];
        int includeCount = 0;
        for (int i = 0; i < n; i++) {
            if (vertices[i] != null && vertices[i].getId() >= 5) {
                include[i] = true;
                includeCount++;
            } else {
                include[i] = false;
            }
        }

        if (includeCount == 0) return new Graph(vertices);

        double[] key = new double[n];
        int[] parent = new int[n];
        boolean[] inMST = new boolean[n];
        for (int i = 0; i < n; i++) {
            key[i] = Double.POSITIVE_INFINITY;
            parent[i] = -1;
            inMST[i] = false;
        }

        // Pick a valid starting vertex
        int start = -1;
        for (int i = 0; i < n; i++) {
            if (include[i]) { start = i; break; }
        }
        if (start == -1) return new Graph(vertices);

        key[start] = 0.0;
        MinHeap<Integer> heap = new MinHeap<>();
        for (int i = 0; i < n; i++) {
            if (include[i]) heap.add(i, key[i]);
        }

        while (heap.size() > 0) {
            MinHeap.Entry<Integer> entry = heap.poll();
            if (entry == null) break;
            int u = entry.getKey();
            if (!include[u] || inMST[u]) continue;

            inMST[u] = true;
            Edge[] outgoing = graph.getOutGoingEdges(u);
            if (outgoing == null) continue;

            for (Edge e : outgoing) {
                if (e == null) continue;
                int v = e.getDest();

                if (v < 0 || v >= n) continue;
                if (!include[v]) continue;
                if (!include[e.getStart()]) continue;
                if (inMST[v]) continue;

                double w = e.priority(optimizingTime);
                if (w < key[v]) {
                    key[v] = w;
                    parent[v] = u;
                    heap.update(v, key[v]);
                }
            }
        }

        // Build MST edges
        Edge[] mstEdges = new Edge[Math.max(0, includeCount - 1)];
        int edgeCount = 0;
        for (int v = 0; v < n; v++) {
            if (!include[v]) continue;
            int p = parent[v];
            if (p != -1 && include[p]) {
                Edge e = graph.getEdge(p, v);
                if (e != null) mstEdges[edgeCount++] = e;
            }
        }

        // Construct final MST graph
        Graph mst = new Graph(vertices);
        for (int i = 0; i < edgeCount; i++) {
            Edge e = mstEdges[i];
            if (e == null) continue;
            mst.addEdge(e);
            Edge back = graph.getOppositeEdge(e);
            if (back != null) mst.addEdge(back);
        }

        return mst;
    }

    /**
     * @param tree a Graph representing a MST of the campus graph
     * @param startVertexID the root of the tree
     * @return an Edge array representing a preorder traversal of tree starting at startVertexID
     */
    public Edge[] preorderTraversal(Graph tree, int startVertexID) {
        Vertex[] vertices = tree.getVertices();
        int n = vertices.length;
        boolean[] visited = new boolean[n];
        Edge[] result = new Edge[n * 2];
        int[] index = new int[1];

        dfsPreorder(tree, startVertexID, visited, result, index);

        Edge[] trimmed = new Edge[index[0]];
        for (int i = 0; i < index[0]; i++) trimmed[i] = result[i];
        return trimmed;
    }


    private void dfsPreorder(Graph tree, int u, boolean[] visited, Edge[] result, int[] index) {
        visited[u] = true;
        Edge[] outgoing = tree.getOutGoingEdges(u);
        for (int i = 0; i < outgoing.length; i++) {
            Edge e = outgoing[i];
            int v = e.getDest();
            if (!visited[v]) {
                result[index[0]++] = e;
                dfsPreorder(tree, v, visited, result, index);
                // Add return edge
                Edge back = tree.getOppositeEdge(e);
                if (back != null) result[index[0]++] = back;
            }
        }
    }

    /**
     * @param tour a tour of the campus that visits every vertex at least once
     * @param optimizingTime whether the tour minimizing time or distance
     * @return a tour in which successive edges are greedily replaced with a single edge
     * if it is faster/shorter and still reaches every vertex at least once
     */
    public Edge[] replaceSuccessiveEdges(Edge[] tour, boolean optimizingTime) {
        if (tour == null || tour.length < 3) return tour;

        Edge[] newTour = new Edge[tour.length];
        int newCount = 0;
        boolean[] seen = new boolean[graph.getVertices().length];

        for (int i = 0; i < tour.length - 1; i++) {
            Edge e1 = tour[i];
            Edge e2 = tour[i + 1];
            if (e1 == null || e2 == null) continue;

            int a = e1.getStart();
            int b = e1.getDest();
            int c = e2.getDest();

            if (b != e2.getStart()) {
                newTour[newCount++] = e1;
                continue;
            }

            Edge direct = graph.getEdge(a, c);
            if (direct != null) {
                double combined = e1.priority(optimizingTime) + e2.priority(optimizingTime);
                double directWeight = direct.priority(optimizingTime);

                if (seen[b] && directWeight < combined) {
                    newTour[newCount++] = direct;
                    i++; // skip the next edge
                    continue;
                }
            }

            newTour[newCount++] = e1;
            seen[a] = true;
            seen[b] = true;
        }

        if (newCount < tour.length) newTour[newCount++] = tour[tour.length - 1];

        Edge[] trimmed = new Edge[newCount];
        for (int i = 0; i < newCount; i++) trimmed[i] = newTour[i];
        return trimmed;
    }

    /**
     * @param start the vertexId associated with the starting vertex
     * @param destination the vertexId associated with the destination vertex
     * @param optimizingTime whether the path is minimizing time or distance
     * @return an Edge array representing the fastest/shortest path to get from start to destination
     */
    public Edge[] dijkstra(int start, int destination, boolean optimizingTime) {
        Vertex[] vertices = this.graph.getVertices();
        int n = vertices.length;

        double[] distance = new double[n];
        int[] prev = new int[n];
        boolean[] visited = new boolean[n];

        for (int i = 0; i < n; i++) {
            distance[i] = Double.POSITIVE_INFINITY;
            visited[i] = false;
            prev[i] = -1;
        }

        distance[start] = 0;

        MinHeap<Integer> minHeap = new MinHeap<>();
        for (int i = 0; i < n; i++) {
            minHeap.add(i,  distance[i]);
        }

        while (minHeap.size() > 0) {
            MinHeap.Entry<Integer> entry = minHeap.poll();
            if (entry == null) break;

            int u = entry.getKey();
            if  (visited[u]) continue;
            visited[u] = true;

            if (u == destination) break;

            Edge[] outgoing = graph.getOutGoingEdges(u);
            for (int i = 0; i < outgoing.length; i++) {
                Edge edge = outgoing[i];
                int v = edge.getDest();
                if (visited[v]) continue;

                double dist = distance[u] + edge.priority(optimizingTime);
                if  (dist < distance[v]) {
                    distance[v] = dist;
                    prev[v] = u;
                    minHeap.update(v, dist);
                }
            }
        }

        int pathLength = 0;
        for (int v = destination; prev[v] != -1; v = prev[v]) {
            pathLength++;
        }

        Edge[] path = new Edge[pathLength];
        int curr = destination;
        for (int i = pathLength - 1; i >= 0; i--) {
            int pred = prev[curr];
            Edge edge = graph.getEdge(pred,  curr);
            path[i]  = edge;
            curr = pred;
        }

        return path;
    }
}