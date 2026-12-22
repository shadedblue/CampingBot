package ca.hapke.campingbot.log;

import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

/**
 * @author Nathan Hapke
 */
@Entity
@Table(name = CategoriedPersistence.TABLE, schema = DatabaseConsumer.SCHEMA)
public class CategoriedPersistence {

	private int id;
	private String container;
	private String category;
	private List<String> values;

	public static final String CONTAINER_NAME = "container";
	public static final String CATEGORY_NAME = "category";
	public static final String TABLE = "categoried";
	public static final String VALUES = "values";

	@Id
	@GeneratedValue(strategy = GenerationType.AUTO)
	public int getId() {
		return id;
	}

	@Column(name = CategoriedPersistence.CONTAINER_NAME)
	public String getContainer() {
		return container;
	}

	@Column(name = CategoriedPersistence.CATEGORY_NAME)
	public String getCategory() {
		return category;
	}

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = TABLE + "_" + VALUES, joinColumns = @JoinColumn(name = "id"))
	@Column(columnDefinition = "text", name = VALUES, nullable = false)
	public List<String> getValues() {
		// FIXME I don't know if this connects to JPA properly.
		if (values == null)
			values = new ArrayList<String>();
		return values;
	}

	public void setId(int id) {
		this.id = id;
	}

	public void setContainer(String container) {
		this.container = container;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public void setValues(List<String> values) {
		this.values = values;
	}

	@Override
	public String toString() {
		StringBuilder builder = new StringBuilder();
		builder.append("CategoriedPersistence [id=");
		builder.append(id);
		builder.append(" ");
		builder.append(container);
		builder.append("->");
		builder.append(category);
		builder.append("]");
		return builder.toString();
	}
}
