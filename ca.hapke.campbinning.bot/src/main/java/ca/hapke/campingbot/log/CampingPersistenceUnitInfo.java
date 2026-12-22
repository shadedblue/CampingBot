package ca.hapke.campingbot.log;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Properties;

import javax.sql.DataSource;

import jakarta.persistence.SharedCacheMode;
import jakarta.persistence.ValidationMode;
import jakarta.persistence.spi.ClassTransformer;
import jakarta.persistence.spi.PersistenceProvider;
import jakarta.persistence.spi.PersistenceUnitInfo;
import jakarta.persistence.spi.PersistenceUnitTransactionType;

/**
 * @author Nathan Hapke
 */
public class CampingPersistenceUnitInfo implements PersistenceUnitInfo {
	
	public static final String JPA_VERSION = "3.2";
	public static final String UNIT_NAME = "campingbot";
	private final List<String> managedClassNames = new ArrayList<>();
	private final List<String> mappingFileNames = new ArrayList<>();
	private DataSource jtaDataSource;
	private DataSource nonJtaDataSource;
	private final Properties properties = new Properties();
	private PersistenceUnitTransactionType transactionType = PersistenceUnitTransactionType.RESOURCE_LOCAL;
	
	public CampingPersistenceUnitInfo() {
	}
	
	public void add(String className) {
		managedClassNames.add(className);
	}
	
	@Override
	public boolean excludeUnlistedClasses() {
		return false;
	}
	
	@Override
	public ClassLoader getClassLoader() {
		return Thread.currentThread().getContextClassLoader();
	}
	
	@Override
	public List<URL> getJarFileUrls() {
//		return Collections.emptyList();
		try {
			return Collections.list(this.getClass().getClassLoader().getResources(""));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
	
	@Override
	public DataSource getJtaDataSource() {
		return jtaDataSource;
	}
	
	@Override
	public List<String> getManagedClassNames() {
		return managedClassNames;
	}
	
	@Override
	public List<String> getMappingFileNames() {
		return mappingFileNames;
	}
	
	@Override
	public ClassLoader getNewTempClassLoader() {
		return null;
	}
	
	@Override
	public DataSource getNonJtaDataSource() {
		return nonJtaDataSource;
	}
	
	@Override
	public String getPersistenceProviderClassName() {
		return PersistenceProvider.class.getName();
	}
	
	@Override
	public String getPersistenceUnitName() {
		return UNIT_NAME;
	}
	
	@Override
	public URL getPersistenceUnitRootUrl() {
		return null;
	}
	
	@Override
	public String getPersistenceXMLSchemaVersion() {
		return JPA_VERSION;
	}
	
	@Override
	public Properties getProperties() {
		return properties;
	}
	
	@Override
	public SharedCacheMode getSharedCacheMode() {
		return SharedCacheMode.UNSPECIFIED;
	}
	
	@Override
	public PersistenceUnitTransactionType getTransactionType() {
		return transactionType;
	}
	
	@Override
	public ValidationMode getValidationMode() {
		return ValidationMode.AUTO;
	}
	
	@Override
	public void addTransformer(ClassTransformer transformer) {
		// TODO Auto-generated method stub
	}
	
	@Override
	public String getScopeAnnotationName() {
		return null;
	}
	
	@Override
	public List<String> getQualifierAnnotationNames() {
		return Collections.emptyList();
	}
	
}
