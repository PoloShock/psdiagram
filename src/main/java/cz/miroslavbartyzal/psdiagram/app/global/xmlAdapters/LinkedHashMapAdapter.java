/*
 * To change this template, choose Tools | Templates
 * and open the template in the editor.
 */
package cz.miroslavbartyzal.psdiagram.app.global.xmlAdapters;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import jakarta.xml.bind.annotation.XmlAttribute;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlValue;
import jakarta.xml.bind.annotation.adapters.XmlAdapter;

/**
 * This class is a JAXB adapter for the LinkedHashMap class.
 *
 * @author Miroslav Bartyzal (miroslavbartyzal@gmail.com)
 */
public final class LinkedHashMapAdapter extends XmlAdapter<LinkedHashMapAdapter.MapType, LinkedHashMap<String, String>>
{

    /**
     * The JAXB marshalling method.
     *
     * @param map the map to marshal
     * @return the XML representation of the given map
     */
    @Override
    public MapType marshal(LinkedHashMap<String, String> map)
    {
        if (map == null) {
            return null;
        }
        MapType mapType = new MapType();
        for (Map.Entry<String, String> entry : map.entrySet()) {
            mapType.entryList.add(new MapEntry(entry.getKey(), entry.getValue()));
        }
        return mapType;
    }

    /**
     * The JAXB unmarshalling method.
     *
     * @param type the MapType instance to unmarshal the object from
     * @return a LinkedHashMap instance
     * @throws java.lang.Exception
     */
    @Override
    public LinkedHashMap<String, String> unmarshal(MapType type) throws Exception
    {
        LinkedHashMap<String, String> map = new LinkedHashMap<>();
        for (MapEntry entry : type.entryList) {
            map.put(entry.key, entry.value);
        }
        return map;
    }

    /**
     * A class that JAXB can process.
     */
    public static class MapType
    {

        @XmlElement(name = "entry")
        private ArrayList<MapEntry> entryList = new ArrayList<>();

        private MapType()
        {
        }

    }

    /**
     * A partial class that JAXB can process.
     */
    public static class MapEntry
    {

        @XmlAttribute(name = "key")
        private String key;
        @XmlValue
        private String value;

        private MapEntry()
        {
        }

        public MapEntry(String key, String value)
        {
            this.key = key;
            this.value = value;
        }

    }

}
